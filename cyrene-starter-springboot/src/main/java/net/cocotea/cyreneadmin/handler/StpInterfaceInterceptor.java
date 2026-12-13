package net.cocotea.cyreneadmin.handler;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.stp.StpInterface;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import net.cocotea.cyreneadmin.enums.IsEnum;
import net.cocotea.cyreneadmin.model.vo.SysMenuVO;
import net.cocotea.cyreneadmin.model.vo.SysRoleVO;
import net.cocotea.cyreneadmin.properties.AppSystemProp;
import net.cocotea.cyreneadmin.service.SysMenuService;
import net.cocotea.cyreneadmin.service.SysRoleService;
import net.cocotea.cyreneadmin.util.LoginUtils;
import org.springframework.stereotype.Component;

import java.math.BigInteger;
import java.util.List;

/**
 * 用户权限 / 角色数据的提供者（Sa-Token 的 StpInterface 实现）
 * <p>
 * 这是「被框架回调」的方法，不是业务接口：控制器上的
 * {@code @SaCheckPermission}、{@code @SaCheckRole} 被执行时，Sa-Token 会调用本类
 * 取回当前用户的权限码 / 角色标识列表，再由框架判断是否放行。
 * <p>
 * 注意：Sa-Token 自身不缓存回调结果，每次校验都会调一次，故这里自带 Redis 缓存开关。
 *
 * @author CoCoTea
 * @version 2.0.0
 */
@Component
@RequiredArgsConstructor
public class StpInterfaceInterceptor implements StpInterface {

    private final SysMenuService sysMenuService;
    private final SysRoleService sysRoleService;
    private final AppSystemProp appSystemProp;

    /**
     * 返回当前用户的权限码集合，如 ["system:user:add", "system:user:delete"]
     * <p>
     * 特别说明：返回 ["*"] 表示拥有全部权限，Sa-Token 见到 * 会直接放行所有权限校验，
     * 所以超级管理员在这里就提前返回，不再查库。
     *
     * @param loginId   当前登录用户 id（Sa-Token 传入的原始值）
     * @param loginType 账号体系标识，多账号体系时才需要区分，本项目只用默认体系
     * @throws NotLoginException 未登录抛 NotLoginException
     * @return 权限码集合
     */
    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        StpUtil.checkLogin();
        BigInteger myLoginId = LoginUtils.parse(loginId);
        // 超级管理员拥有全部权限：返回 "*" 让框架不逐条比对，省掉后面的查询
        if (sysRoleService.isSuperAdmin(myLoginId)) {
            return List.of("*");
        }

        // 取该用户被授予的菜单/按钮：
        //   开了缓存 -> 先读 Redis，未命中则回源（cachePermission 内部会写回缓存，TTL 24 小时）
        //   关了缓存 -> 每次直接查库（4 条 SQL：用户->角色->角色菜单->菜单）
        List<SysMenuVO> menus;
        if (appSystemProp.getPermissionCache()) {
            menus = sysMenuService.getCachePermission(myLoginId);
            if (menus == null) {
                menus = sysMenuService.cachePermission(myLoginId);
            }
        } else {
            // IsEnum.N.getCode() 即 is_menu = 0：只取按钮级权限，目录/菜单不参与接口鉴权
            menus = sysMenuService.listByUserId(IsEnum.N.getCode());
        }

        // 统一把菜单对象投影成权限码，并过滤空值：
        // 两条数据来源（缓存 / 查库）走同一段转换，避免出现「开缓存与关缓存结果不一致」
        return menus.stream()
                .map(SysMenuVO::getPermissionCode)
                .filter(StrUtil::isNotBlank)
                .toList();
    }

    /**
     * 返回当前用户的角色标识集合，如 ["role:super:admin"]
     * <p>
     * 供 {@code @SaCheckRole} 使用；超管不做旁路，因为角色校验本身就是要判断「有没有这个角色」。
     * <p>
     * 与权限缓存共用 {@code myapp.permission-cache} 开关：开启后先读 Redis，未命中再回源并写回。
     * 缓存失效点：用户角色变更、角色授权/改名/删除都会清理该缓存。
     *
     * @param loginId   当前登录用户 id
     * @param loginType 账号体系标识，本项目只用默认体系
     * @throws NotLoginException 未登录抛 NotLoginException
     * @return 当前用户的角色标识集合
     */
    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        StpUtil.checkLogin();
        BigInteger myLoginId = LoginUtils.parse(loginId);
        List<SysRoleVO> roles;
        if (appSystemProp.getPermissionCache()) {
            roles = sysRoleService.getCacheRole(myLoginId);
            if (roles == null) {
                roles = sysRoleService.cacheRole(myLoginId);
            }
        } else {
            roles = sysRoleService.loadByUserId(myLoginId);
        }
        return roles.stream()
                .map(SysRoleVO::getRoleKey)
                .filter(StrUtil::isNotBlank)
                .toList();
    }
}
