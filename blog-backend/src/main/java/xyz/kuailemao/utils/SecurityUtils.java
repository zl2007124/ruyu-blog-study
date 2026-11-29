package xyz.kuailemao.utils;

import org.springframework.stereotype.Component;

/**
 * 安全上下文工具类（Day 7 实现）。
 *
 * 作用：从 Spring Security 的 SecurityContextHolder 里取出当前登录用户信息，
 * 供业务代码方便地获取"当前是谁在操作"。
 *
 * 学习点：SecurityContextHolder 是 ThreadLocal 存储，每个请求线程独立。
 */
@Component
public class SecurityUtils {

    /**
     * 获取当前登录用户的 id
     * @return 用户 id，未登录返回 null
     */
    public Long getCurrentUserId() {
        // TODO: Day 7 实现 —— 从 SecurityContextHolder 取出 LoginUser，返回 id
        throw new UnsupportedOperationException("TODO: Day 7 实现 getCurrentUserId");
    }
}
