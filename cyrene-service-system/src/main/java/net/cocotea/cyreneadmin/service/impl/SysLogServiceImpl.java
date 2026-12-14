package net.cocotea.cyreneadmin.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.thread.ThreadUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.noear.solon.data.annotation.Tran;
import org.springframework.transaction.annotation.Transactional;
import net.cocotea.cyreneadmin.model.dto.SysLogAddDTO;
import net.cocotea.cyreneadmin.model.dto.SysLogPageDTO;
import net.cocotea.cyreneadmin.model.dto.SysLogUpdateDTO;
import net.cocotea.cyreneadmin.model.po.SysLog;
import net.cocotea.cyreneadmin.model.vo.SysLogVO;
import net.cocotea.cyreneadmin.properties.AppSystemProp;
import net.cocotea.cyreneadmin.service.SysLogService;
import net.cocotea.cyreneadmin.enums.LogStatusEnum;
import net.cocotea.cyreneadmin.enums.LogTypeEnum;
import net.cocotea.cyreneadmin.model.ApiPage;
import net.cocotea.cyreneadmin.model.BusinessException;
import net.cocotea.cyreneadmin.util.LoginUtils;
import org.sagacity.sqltoy.dao.LightDao;
import org.sagacity.sqltoy.model.Page;

import java.math.BigInteger;
import java.util.List;
import java.util.Map;

@Slf4j
@RequiredArgsConstructor
public class SysLogServiceImpl implements SysLogService {

    private final AppSystemProp appSystemProp;
    private final LightDao lightDao;

    @Override
    public boolean add(SysLogAddDTO param) throws BusinessException {
        // 入参 DTO 无 sqltoy 实体元信息，落库前需转换为 PO。
        // 两个枚举字段必须排除在自动拷贝之外：DTO 里是枚举、PO 里是 TINYINT 对应的 Integer，
        // 让 BeanUtil 自动转换会按字符串解析，这里改为下面显式取 code。
        SysLog sysLog = BeanUtil.toBean(param, SysLog.class,
                CopyOptions.create().setIgnoreProperties("logType", "logStatus"));
        if (param.getLogType() != null) {
            sysLog.setLogType(param.getLogType().getCode());
        }
        if (param.getLogStatus() != null) {
            sysLog.setLogStatus(param.getLogStatus().getCode());
        }
        return lightDao.save(sysLog) != null;
    }

    @Tran
    @Transactional
    @Override
    public boolean deleteBatch(List<BigInteger> idList) throws BusinessException {
        if (idList == null || idList.isEmpty()) {
            return false;
        }

        return lightDao.deleteByIds(SysLog.class, idList) > 0;
    }

    @Override
    public boolean update(SysLogUpdateDTO param) throws BusinessException {
        return false;
    }

    @Override
    public boolean delete(BigInteger id) {
        return lightDao.deleteByIds(SysLog.class, id) > 0;
    }

    @Override
    public ApiPage<SysLogVO> listByPage(SysLogPageDTO pageDTO) throws BusinessException {
        String operator = pageDTO.getSysLog().getOperator();

        Map<String, Object> sysLogMap = BeanUtil.beanToMap(pageDTO.getSysLog());
        sysLogMap.put("operator", operator);

        Page<SysLogVO> logVOPage = ApiPage.create(pageDTO);
        Page<SysLogVO> page = lightDao.findPage(logVOPage, "sys_log_JOIN_findList", sysLogMap, SysLogVO.class);

        return ApiPage.rest(page);
    }

    @Override
    public void saveByLogType(LogTypeEnum logType, String realIp, String methodName, String apiPath) {
        if (!appSystemProp.getSaveLog()) {
            return;
        }
        // Sa-Token 上下文基于 ThreadLocal，操作人必须在请求线程内解析，异步线程中取不到
        BigInteger operator = LoginUtils.loginId();
        ThreadUtil.execAsync(() -> {
            SysLogAddDTO param = new SysLogAddDTO()
                .setIpAddress(realIp)
                .setLogType(logType)
                .setRequestWay(methodName)
                .setApiPath(apiPath)
                .setOperator(operator)
                .setLogStatus(LogStatusEnum.SUCCESS);
            try {
                add(param);
            } catch (Exception e) {
                // 异步任务无调用方，记录日志即可，不可外抛
                log.warn("保存登录日志失败, logType={}, ip={}", logType, realIp, e);
            }
        });
    }

    @Override
    public void saveErrorLog(String realIp, String methodName, String apiPath) {
        if (!appSystemProp.getSaveLog()) {
            return;
        }
        try {
            // 未登录 / 权限不足等异常同样需要错误审计，operator 允许为空
            SysLogAddDTO param = new SysLogAddDTO()
                .setIpAddress(realIp)
                .setLogType(LogTypeEnum.OPERATION)
                .setRequestWay(methodName)
                .setApiPath(apiPath)
                .setOperator(LoginUtils.loginId())
                .setLogStatus(LogStatusEnum.ERROR);
            add(param);
        } catch (Exception e) {
            // 本方法在全局异常处理器内被调用，记录日志失败不能影响统一响应
            log.warn("保存错误日志失败, ip={}", realIp, e);
        }
    }
}
