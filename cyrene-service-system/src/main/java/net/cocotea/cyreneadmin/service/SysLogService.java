package net.cocotea.cyreneadmin.service;

import net.cocotea.cyreneadmin.enums.LogTypeEnum;
import net.cocotea.cyreneadmin.model.dto.SysLogAddDTO;
import net.cocotea.cyreneadmin.model.dto.SysLogPageDTO;
import net.cocotea.cyreneadmin.model.vo.SysLogVO;
import net.cocotea.cyreneadmin.model.ApiPage;
import net.cocotea.cyreneadmin.model.BusinessException;

/**
 * 系统日志服务
 * <p>
 * <b>刻意不继承 {@code BaseService}</b>：系统日志是审计数据，只允许「追加」和「查询」，
 * 不提供 update / delete / deleteBatch。不继承基接口，等于在编译期就拒绝了这条能力，
 * 而不是靠 Controller 层忘记暴露接口来「凑巧」做到。
 * <p>
 * 若将来确实需要按期清理历史数据，应显式新增一个带独立权限与审计的维护接口，
 * 而不是把通用删除能力放回来。
 *
 * @author CoCoTea
 * @version 2.0.0
 */
public interface SysLogService {

    /**
     * 保存一条日志
     *
     * @param param 日志内容
     * @return 成功返回 true
     * @throws BusinessException 业务异常
     */
    boolean add(SysLogAddDTO param) throws BusinessException;

    /**
     * 分页查询
     *
     * @param param 查询条件
     * @return 分页结果
     * @throws BusinessException 业务异常
     */
    ApiPage<SysLogVO> listByPage(SysLogPageDTO param) throws BusinessException;

    /**
     * 通过日志类型保存
     *
     * @param logType    {@link LogTypeEnum}
     * @param realIp     请求真实IP
     * @param methodName 请求方法（GET/POST 等）
     * @param apiPath    接口请求路径
     */
    void saveByLogType(LogTypeEnum logType, String realIp, String methodName, String apiPath);

    /**
     * 错误日志保存
     *
     * @param realIp     请求真实IP
     * @param methodName 请求方法（GET/POST 等）
     * @param apiPath    接口请求路径
     */
    void saveErrorLog(String realIp, String methodName, String apiPath);
}
