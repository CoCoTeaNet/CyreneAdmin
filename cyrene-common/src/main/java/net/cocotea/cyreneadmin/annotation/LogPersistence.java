package net.cocotea.cyreneadmin.annotation;

import net.cocotea.cyreneadmin.enums.LogTypeEnum;

import java.lang.annotation.*;

/**
 * 在Controller层使用该注解可以让操作日志持久化
 *
 * @author CoCoTea
 * @version 1.0.4
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD})
@Documented
public @interface LogPersistence {

    /**
     * 日志类型，见 {@link LogTypeEnum}
     */
    LogTypeEnum logType() default LogTypeEnum.OPERATION;

    /**
     * 描述信息
     */
    String desc() default "";

}

