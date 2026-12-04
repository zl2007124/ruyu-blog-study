package xyz.kuailemao.utils;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import xyz.kuailemao.domain.LoginUser;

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
        // 1. 取出当前请求的认证信息
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        // 2. 没有认证信息，或者没有通过认证
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }

        // 3. 取出身份对象
        Object principal = authentication.getPrincipal();

        // 未登录时也可能存在匿名身份，它不是 LoginUser
        if (!(principal instanceof LoginUser)) {
            return null;
        }

        // 4. 确认类型后，转换成我们放进去的 LoginUser
        LoginUser loginUser = (LoginUser) principal;

        if (loginUser.getUser() == null) {
            return null;
        }

        // 5. 返回用户编号
        return loginUser.getUser().getId();
    }
}
