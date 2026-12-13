package net.cocotea.cyreneadmin.util;

import cn.dev33.satoken.stp.StpUtil;

import java.math.BigInteger;

/**
 * 登录工具类
 *
 * @author CoCoTea
 * @version 2.0.0
 */
public class LoginUtils {

    /**
     * 获取登录ID
     *
     * @return 如果未登录返回null
     */
    public static BigInteger loginId() {
        BigInteger id = null;
        try {
            id = toBigInteger(StpUtil.getLoginId());
        } catch (Exception ignored) {
        }
        return id;
    }

    /**
     * 获取登录ID（抛出异常）
     *
     * @return 登录ID
     */
    public static BigInteger loginIdEx() {
        return toBigInteger(StpUtil.getLoginId());
    }

    /**
     * 解析登录ID
     *
     * @param loginId 登录id
     * @return 登录ID，入参为null时返回null
     */
    public static BigInteger parse(Object loginId) {
        return toBigInteger(loginId);
    }

    /**
     * 把各类来源的登录id统一转成 BigInteger
     * <p>
     * 先按真实类型直接转换，只有 String 才走「toString + parseLong」解析：
     * 少了两次无谓的字符串往返，也不会把 BigInteger 先压成 Long 再放大（超出 Long 范围会静默截断）。
     *
     * @param loginId 登录id，可能来自 Sa-Token（通常是 String），也可能是业务直接传入的数字
     * @return 登录ID，入参为null时返回null
     * @throws NumberFormatException 无法解析为数字时抛出
     */
    private static BigInteger toBigInteger(Object loginId) {
        if (loginId == null) {
            return null;
        }
        // 已是目标类型，原样返回
        if (loginId instanceof BigInteger value) {
            return value;
        }
        // 常见装箱类型直接取值，不必绕字符串
        if (loginId instanceof Long value) {
            return BigInteger.valueOf(value);
        }
        if (loginId instanceof Number value) {
            return BigInteger.valueOf(value.longValue());
        }
        // 兜底：String 以及其它 toString 后是数字的实现
        return BigInteger.valueOf(Long.parseLong(loginId.toString()));
    }

}
