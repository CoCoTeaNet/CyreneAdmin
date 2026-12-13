package net.cocotea.cyreneadmin.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import net.cocotea.cyreneadmin.model.dto.SysRoleAddDTO;
import net.cocotea.cyreneadmin.model.dto.SysRoleGrantDTO;
import net.cocotea.cyreneadmin.model.dto.SysRolePageDTO;
import net.cocotea.cyreneadmin.model.dto.SysRoleUpdateDTO;
import net.cocotea.cyreneadmin.model.vo.SysRoleVO;
import net.cocotea.cyreneadmin.service.SysRoleService;
import net.cocotea.cyreneadmin.model.ApiPage;
import net.cocotea.cyreneadmin.annotation.LogPersistence;
import net.cocotea.cyreneadmin.model.ApiResult;
import net.cocotea.cyreneadmin.model.BusinessException;
import org.noear.solon.annotation.*;
import org.noear.solon.validation.annotation.Valid;
import org.noear.solon.validation.annotation.Validated;

import java.math.BigInteger;
import java.util.List;

/**
 * 系统角色管理接口
 *
 * @author CoCoTea
 * @version 2.0.0
 */
@Mapping("/system/role")
@Controller
@Valid
public class SysRoleController {

    @Inject
    private SysRoleService sysRoleService;

    /**
     * 新增角色
     *
     * @param addDTO {@link SysRoleAddDTO}
     * @return 成功返回TRUE
     */
    @LogPersistence
    @SaCheckPermission("system:role:add")
    @Post
    @Mapping("/add")
    public ApiResult<Boolean> add(@Validated @Body SysRoleAddDTO addDTO) throws BusinessException {
        boolean b = sysRoleService.add(addDTO);
        return ApiResult.ok(b);
    }

    /**
     * 更新角色信息
     *
     * @param updateDTO {@link SysRoleUpdateDTO}
     * @return 成功返回TRUE
     */
    @LogPersistence
    @SaCheckPermission("system:role:update")
    @Post @Mapping("/update")
    public ApiResult<Boolean> update(@Validated @Body SysRoleUpdateDTO updateDTO) throws BusinessException {
        boolean b = sysRoleService.update(updateDTO);
        return ApiResult.ok(b);
    }

    /**
     * 删除角色
     *
     * @param id 角色ID
     * @return 成功返回TRUE
     */
    @LogPersistence
    @SaCheckPermission("system:role:delete")
    @Post @Mapping("/delete/{id}")
    public ApiResult<Boolean> delete(@Path("id") BigInteger id) throws BusinessException {
        boolean b = sysRoleService.delete(id);
        return ApiResult.ok(b);
    }

    /**
     * 批量删除角色
     *
     * @param idList 角色ID集合
     * @return 成功返回TRUE
     */
    @LogPersistence
    @SaCheckPermission("system:role:delete")
    @Post @Mapping("/deleteBatch")
    public ApiResult<Boolean> deleteBatch(@Body List<BigInteger> idList) throws BusinessException {
        boolean b = sysRoleService.deleteBatch(idList);
        return ApiResult.ok(b);
    }

    /**
     * 给角色赋予权限（按菜单/权限分区替换，空集合清空该分区）
     *
     * @param grantDTO {@link SysRoleGrantDTO}
     * @return 成功返回TRUE
     */
    @LogPersistence
    @SaCheckPermission("system:role:grant")
    @Post @Mapping("/grantPermissionsByRoleId")
    public ApiResult<Boolean> grantPermissionsByRoleId(@Validated @Body SysRoleGrantDTO grantDTO) throws BusinessException {
        boolean b = sysRoleService.grantPermissionsByRoleId(grantDTO);
        return ApiResult.ok(b);
    }

    /**
     * 分页查询角色
     *
     * @param pageDTO {@link SysRolePageDTO}
     * @return {@link ApiPage<SysRoleVO>}
     */
    @SaCheckRole(value = {"role:super:admin", "role:simple:admin"}, mode = SaMode.OR)
    @Post @Mapping("/listByPage")
    public ApiResult<ApiPage<SysRoleVO>> listByPage(@Validated @Body SysRolePageDTO pageDTO) throws BusinessException {
        ApiPage<SysRoleVO> p = sysRoleService.listByPage(pageDTO);
        return ApiResult.ok(p);
    }
}
