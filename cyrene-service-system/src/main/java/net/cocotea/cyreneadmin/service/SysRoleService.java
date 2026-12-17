package net.cocotea.cyreneadmin.service;

import net.cocotea.cyreneadmin.model.dto.SysRoleAddDTO;
import net.cocotea.cyreneadmin.model.dto.SysRoleGrantDTO;
import net.cocotea.cyreneadmin.model.dto.SysRolePageDTO;
import net.cocotea.cyreneadmin.model.dto.SysRoleUpdateDTO;
import net.cocotea.cyreneadmin.model.vo.SysRoleVO;
import net.cocotea.cyreneadmin.model.ApiPage;
import net.cocotea.cyreneadmin.model.BusinessException;

import java.math.BigInteger;
import java.util.List;

/**
 * 角色服务类
 * @date 2022-1-17 17:14:06
 * @author CoCoTea
 */
public interface SysRoleService extends BaseService<ApiPage<SysRoleVO>, SysRolePageDTO, SysRoleAddDTO, SysRoleUpdateDTO> {
    /**
     * 给角色赋予权限（按菜单/权限分区替换，空集合清空该分区）
     * @param grantDTO 授权入参
     * @return 成功返回true
     * @throws BusinessException 业务异常
     */
    boolean grantPermissionsByRoleId(SysRoleGrantDTO grantDTO) throws BusinessException;

    /**
     * 通过用户ID获取角色
     * <p>
     * 直接查库，始终返回最新数据。用于鉴权判定等不允许读到过期数据的场景；
     * 仅用于 {@code @SaCheckRole} 取角色标识时，可走 {@link #getCacheRole} / {@link #cacheRole}。
     *
     * @param userId 用户id
     * @return 角色
     */
    List<SysRoleVO> loadByUserId(BigInteger userId);

    /**
     * 缓存用户角色
     * <p>
     * 查库取最新角色并写入 Redis（TTL 24 小时），返回写入的角色集合。
     *
     * @param userId 用户id
     * @return 用户角色
     */
    List<SysRoleVO> cacheRole(BigInteger userId);

    /**
     * 获取用户缓存角色
     *
     * @param userId 用户id
     * @return 用户角色，缓存不存在返回 null
     */
    List<SysRoleVO> getCacheRole(BigInteger userId);

    /**
     * 清除指定用户的角色缓存（用户角色关系变化时调用）
     *
     * @param userId 用户id
     */
    void clearUserRoleCache(BigInteger userId);

    /**
     * 是否超级管理员（拥有全部菜单与权限，不受授权关联约束）
     * @param userId 用户id
     * @return 是返回true
     */
    boolean isSuperAdmin(BigInteger userId);
}
