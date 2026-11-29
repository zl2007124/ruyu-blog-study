package xyz.kuailemao.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 限流拦截器（Day 13 实现）。
 *
 * 作用：配合 @AccessLimit 注解，用 Redis 计数器实现接口限流。
 *
 * 需要实现：
 * 1. 判断目标方法有没有 @AccessLimit 注解，没有则直接放行
 * 2. 用"用户标识 + 方法"构造 Redis key（如 "limit:login:用户ip"）
 * 3. 用 Redis 自增计数：第一次访问设过期时间（seconds 秒），周期内超过 maxCount 次就拒绝
 * 4. 超限时返回 RESPONSE_FREQUENTLY 错误
 *
 * 学习点：Redis INCR + EXPIRE 组合实现"固定窗口限流"。
 */
@Component
public class AccessLimitInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // TODO: Day 13 实现限流逻辑
        return true;
    }
}
