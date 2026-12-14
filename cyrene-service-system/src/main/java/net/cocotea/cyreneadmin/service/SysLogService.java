package net.cocotea.cyreneadmin.service;

import net.cocotea.cyreneadmin.enums.LogTypeEnum;
import net.cocotea.cyreneadmin.model.dto.SysLogAddDTO;
import net.cocotea.cyreneadmin.model.dto.SysLogPageDTO;
import net.cocotea.cyreneadmin.model.dto.SysLogUpdateDTO;
import net.cocotea.cyreneadmin.model.vo.SysLogVO;
import net.cocotea.cyreneadmin.model.ApiPage;
import net.cocotea.cyreneadmin.model.BusinessException;

/**
 * @author CoCoTea
 * @version 2.0.0
 */
public interface SysLogService extends BaseService<ApiPage<SysLogVO>, SysLogPageDTO, SysLogAddDTO, SysLogUpdateDTO> {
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
