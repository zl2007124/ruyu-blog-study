package xyz.kuailemao.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 操作日志注解。
 * 标注在 Controller 方法上，配合 AOP 切面自动记录操作日志。
 * （注解定义已提供，切面 LogAspect 需要你自己实现）
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface LogAnnotation {

    /** 模块名，如 "文章"、"用户" */
    String module() default "";

    /** 操作描述，如 "新增文章" */
    String operation() default "";
}
