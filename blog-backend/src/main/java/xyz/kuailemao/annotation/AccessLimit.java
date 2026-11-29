package xyz.kuailemao.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Redis 限流注解。
 * （框架层注解定义已提供，配套的拦截器 AccessLimitInterceptor 需要你自己实现）
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AccessLimit {

    /** 限制周期（秒） */
    int seconds();

    /** 周期内最大次数 */
    int maxCount();

    /** 触发限制时的提示 */
    String msg() default "操作过于频繁，请稍后再试";
}
