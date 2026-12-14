package net.cocotea.cyreneadmin.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 操作类型枚举值（显示标签见字典 log_type）
 *
 * @author 李小平
 * @version v1.0.0
 */
@Getter
@AllArgsConstructor
public enum LogTypeEnum {
    /**
     * 登录
     */
    LOGIN(1, "登录"),
    /**
     * 操作
     */
    OPERATION(2, "操作"),
    /**
     * 登出
     */
    LOGOUT(3, "登出");

    final Integer code;
    final String name;
}
