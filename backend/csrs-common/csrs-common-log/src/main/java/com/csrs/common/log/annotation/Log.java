package com.csrs.common.log.annotation;

import java.lang.annotation.*;

/**
 * 操作日志注解 — 标注在 Controller 方法上自动记录操作日志
 *
 * @author CSRS Team
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Log {
    String value() default "";
    String category() default "默认";
    Level level() default Level.INFO;

    enum Level { DEBUG, INFO, WARN, ERROR }
}
