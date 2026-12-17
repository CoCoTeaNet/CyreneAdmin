package net.cocotea.cyreneadmin.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import net.cocotea.cyreneadmin.model.dto.SysLogPageDTO;
import net.cocotea.cyreneadmin.model.vo.SysLogVO;
import net.cocotea.cyreneadmin.service.SysLogService;
import net.cocotea.cyreneadmin.model.ApiPage;
import net.cocotea.cyreneadmin.model.ApiResult;
import net.cocotea.cyreneadmin.model.BusinessException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 系统用户访问日志接口
 * <p>
 * 只提供查询。系统日志属于审计数据，不允许通过接口修改或删除，
 * 因此这里没有 delete / deleteBatch 端点，{@code SysLogService} 也不继承通用 CRUD 基接口。
 *
 * @author CoCoTea
 * @version v2.0.0
 */
@RestController
@RequestMapping("/system/log")
public class SysLogController {

    @Resource
    private SysLogService sysLogService;

    /**
     * 列表分页查询
     *
     * @param sysLogPageDTO {@link SysLogPageDTO}
     * @return {@link ApiPage<SysLogVO>}
     */
    @SaCheckRole(value = {"role:super:admin", "role:simple:admin"}, mode = SaMode.OR)
    @PostMapping("/listByPage")
    public ApiResult<ApiPage<SysLogVO>> pageApiResult(@Valid @RequestBody SysLogPageDTO sysLogPageDTO) throws BusinessException {
        ApiPage<SysLogVO> p = sysLogService.listByPage(sysLogPageDTO);
        return ApiResult.ok(p);
    }
}
