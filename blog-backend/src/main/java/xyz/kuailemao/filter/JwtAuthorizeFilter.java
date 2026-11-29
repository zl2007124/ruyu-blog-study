package xyz.kuailemao.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.filter.OncePerRequestFilter;
import xyz.kuailemao.utils.JwtUtils;

import java.io.IOException;

/**
 * JWT 校验过滤器（核心，Day 6 实现）。
 *
 * 作用：每个请求进来，先从请求头取出 token，校验合法后把用户信息放进
 * SecurityContext，后续 Security 鉴权就能识别"当前是谁"。
 *
 * 需要实现：
 * 1. 从请求头（如 Authorization: Bearer xxx）取出 token
 * 2. 用 JwtUtils 校验 token，解析出用户 id
 * 3. 根据用户 id 查出用户信息（含角色、权限），构造成 LoginUser 放入 SecurityContext
 * 4. token 无效/缺失：不抛异常，直接放行（让后面的鉴权规则决定是否拦截）
 *
 * 学习点：OncePerRequestFilter 保证每个请求只执行一次。
 */
public class JwtAuthorizeFilter extends OncePerRequestFilter {

    @Autowired
    private JwtUtils jwtUtils;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        // TODO: Day 6 实现 JWT 校验逻辑
        filterChain.doFilter(request, response);
    }
}
