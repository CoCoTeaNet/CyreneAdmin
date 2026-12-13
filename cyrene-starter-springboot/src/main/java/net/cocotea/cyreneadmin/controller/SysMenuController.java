package net.cocotea.cyreneadmin.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import cn.hutool.core.lang.tree.Tree;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import net.cocotea.cyreneadmin.model.dto.SysMenuAddDTO;
import net.cocotea.cyreneadmin.model.dto.SysMenuPageDTO;
import net.cocotea.cyreneadmin.model.dto.SysMenuTreeDTO;
import net.cocotea.cyreneadmin.model.dto.SysMenuUpdateDTO;
import net.cocotea.cyreneadmin.model.vo.SysMenuVO;
import net.cocotea.cyreneadmin.service.SysMenuService;
import net.cocotea.cyreneadmin.model.ApiPage;
import net.cocotea.cyreneadmin.model.ApiResult;
import net.cocotea.cyreneadmin.model.BusinessException;
import net.cocotea.cyreneadmin.annotation.LogPersistence;
import org.springframework.web.bind.annotation.*;

import java.math.BigInteger;
import java.util.List;

/**
 * 系统菜单或权限管理接口
 *
 * @author CoCoTea
 * @version v2.0.0
 */
@RestController
@RequestMapping("/system/menu")
public class SysMenuController {
    @Resource
    private SysMenuService sysMenuService;

    /**
     * 新增菜单或权限
     *
     * @param addDTO {@link SysMenuAddDTO}
     * @return 成功返回TRUE
     */
    @LogPersistence
    @SaCheckPermission("system:menu:add")
    @PostMapping("add")
    public ApiResult<Boolean> add(@Valid @RequestBody SysMenuAddDTO addDTO) throws BusinessException {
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
    @PostMapping("deleteBatch")
    public ApiResult<Boolean> deleteBatch(@Valid @RequestBody List<BigInteger> idList) throws BusinessException {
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
    @PostMapping("update")
    public ApiResult<Boolean> update(@Valid @RequestBody SysMenuUpdateDTO updateDTO) throws BusinessException {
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
    @PostMapping("listByPage")
    public ApiResult<ApiPage<SysMenuVO>> listByPage(@Valid @RequestBody SysMenuPageDTO pageDTO) throws BusinessException {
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
    @PostMapping("listByTree")
    public ApiResult<List<Tree<BigInteger>>> listByTree(@Valid @RequestBody SysMenuTreeDTO pageDTO) {
        return ApiResult.ok(sysMenuService.listByTree(pageDTO));
    }

    /**
     * 通关角色获取菜单或权限
     *
     * @param pageDTO {@link SysMenuPageDTO}
     * @return {@link List<SysMenuVO>}
     */
    @SaCheckRole(value = {"role:super:admin", "role:simple:admin"}, mode = SaMode.OR)
    @PostMapping("listByTreeAsRoleSelection")
    public ApiResult<List<Tree<BigInteger>>> listByTreeAsRoleSelection(@Valid @RequestBody SysMenuTreeDTO pageDTO) {
        return ApiResult.ok(sysMenuService.listByTreeAsRoleSelection(pageDTO));
    }

    /**
     * 通过角色获取已授权菜单
     *
     * @param roleId 角色ID
     * @param isMenu 分区：1菜单 0权限按钮，不传不过滤
     * @return {@link List<SysMenuVO>}
     */
    @SaCheckRole(value = {"role:super:admin", "role:simple:admin"}, mode = SaMode.OR)
    @GetMapping("listByRoleId/{roleId}")
    public ApiResult<List<SysMenuVO>> listByRoleId(@PathVariable("roleId") BigInteger roleId,
                                                   @RequestParam(value = "isMenu", required = false) Integer isMenu) {
        List<SysMenuVO> menus = sysMenuService.listByRoleId(roleId, isMenu);
        return ApiResult.ok(menus);
    }
}
