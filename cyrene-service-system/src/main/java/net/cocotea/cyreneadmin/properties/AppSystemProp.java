package net.cocotea.cyreneadmin.properties;

import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 默认值配置项
 *
 * @author CoCoTea
 * @version 2.0.0
 */
@Accessors(chain = true)
@Data
public class AppSystemProp {

    /**
     * 默认密码
     */
    private String password;

    /**
     * 密码加密的盐
     */
    private String passwordSalt;

    /**
     * 是否开启权限/角色缓存: true开启，false关闭
     * <p>
     * 开启后 {@code @SaCheckPermission} 走 {@code USER_PERMISSION_<userId>}、
     * {@code @SaCheckRole} 走 {@code USER_ROLE_<userId>} 两份 Redis 缓存（TTL 24 小时）。
     */
    private Boolean permissionCache;

    /**
     * 是否开启系统日志保存功能
     */
    private Boolean saveLog;

    /**
     * 路由放行地址
     */
    private String excludes;

    /**
     * 头像保存路径
     */
    private String avatarPath;

    /**
     * 支持的文件格式
     */
    private String supportFiletype;

}
