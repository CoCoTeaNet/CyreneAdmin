package net.cocotea.cyreneadmin.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import cn.hutool.core.lang.tree.Tree;
import net.cocotea.cyreneadmin.model.dto.SysMenuAddDTO;
import net.cocotea.cyreneadmin.model.dto.SysMenuPageDTO;
import net.cocotea.cyreneadmin.model.dto.SysMenuTreeDTO;
import net.cocotea.cyreneadmin.model.dto.SysMenuUpdateDTO;
import net.cocotea.cyreneadmin.model.vo.SysMenuVO;
import net.cocotea.cyreneadmin.service.SysMenuService;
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
 * 系统菜单或权限管理接口
 *
 * @author CoCoTea
 * @version v2.0.0
 */
@Controller
@Mapping("/system/menu")
@Valid
public class SysMenuController {
    @Inject
    private SysMenuService sysMenuService;

    /**
     * 新增菜单或权限
     *
     * @param addDTO {@link SysMenuAddDTO}
     * @return 成功返回TRUE
     */
    @LogPersistence
    @SaCheckPermission("system:menu:add")
    @Post
    @Mapping("add")
    public ApiResult<Boolean> add(@Validated @Body SysMenuAddDTO addDTO) throws BusinessException {
        boolean b = sysMenuService.add(addDTO);
        return ApiResult.ok(b);
    }

    /**
     * 批量删除菜单或权限
     *
     * @param idList ID集合
     * @return 成功返回TRUE
     */
    @LogPersistence
    @SaCheckPermission("system:menu:delete")
    @Post
    @Mapping("deleteBatch")
    public ApiResult<Boolean> deleteBatch(@Validated @Body List<BigInteger> idList) throws BusinessException {
        boolean b = sysMenuService.deleteBatch(idList);
        return ApiResult.ok(b);
    }

    /**
     * 更新菜单或权限信息
     *
     * @param updateDTO {@link SysMenuUpdateDTO}
     * @return 成功返回TRUE
     */
    @LogPersistence
    @SaCheckPermission("system:menu:update")
    @Post
    @Mapping("update")
    public ApiResult<Boolean> update(@Validated @Body SysMenuUpdateDTO updateDTO) throws BusinessException {
        boolean b = sysMenuService.update(updateDTO);
        return ApiResult.ok(b);
    }

    /**
     * 分页查询菜单或权限
     *
     * @param pageDTO {@link SysMenuPageDTO}
     * @return {@link ApiPage<SysMenuVO>}
     */
    @SaCheckRole(value = {"role:super:admin", "role:simple:admin"}, mode = SaMode.OR)
    @Post
    @Mapping("listByPage")
    public ApiResult<ApiPage<SysMenuVO>> listByPage(@Validated @Body SysMenuPageDTO pageDTO) throws BusinessException {
        ApiPage<SysMenuVO> menus = sysMenuService.listByPage(pageDTO);
        return ApiResult.ok(menus);
    }

    /**
     * 查询菜单或权限树形数据
     *
     * @param pageDTO {@link SysMenuPageDTO}
     * @return {@link SysMenuVO}
     */
    @SaCheckRole(value = {"role:super:admin", "role:simple:admin"}, mode = SaMode.OR)
    @Post
    @Mapping("listByTree")
    public ApiResult<List<Tree<BigInteger>>> listByTree(@Validated @Body SysMenuTreeDTO pageDTO) {
        return ApiResult.ok(sysMenuService.listByTree(pageDTO));
    }

    /**
     * 通关角色获取菜单或权限
     *
     * @param pageDTO {@link SysMenuPageDTO}
     * @return {@link SysMenuVO}
     */
    @SaCheckRole(value = {"role:super:admin", "role:simple:admin"}, mode = SaMode.OR)
    @Post
    @Mapping("listByTreeAsRoleSelection")
    public ApiResult<List<Tree<BigInteger>>> listByTreeAsRoleSelection(@Validated @Body SysMenuTreeDTO pageDTO) {
        return ApiResult.ok(sysMenuService.listByTreeAsRoleSelection(pageDTO));
    }

    /**
     * 通过角色获取已授权菜单
     *
     * @param roleId 角色ID
     * @param isMenu 分区：1菜单 0权限按钮，不传不过滤
     * @return {@link SysMenuVO}
     */
    @SaCheckRole(value = {"role:super:admin", "role:simple:admin"}, mode = SaMode.OR)
    @Get
    @Mapping("listByRoleId/{roleId}")
    public ApiResult<List<SysMenuVO>> listByRoleId(@Path("roleId") BigInteger roleId,
                                                   @Param(value = "isMenu", required = false) Integer isMenu) {
        List<SysMenuVO> menus = sysMenuService.listByRoleId(roleId, isMenu);
        return ApiResult.ok(menus);
    }
}
