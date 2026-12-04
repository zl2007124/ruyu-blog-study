package xyz.kuailemao.filter;

import com.auth0.jwt.exceptions.JWTVerificationException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import xyz.kuailemao.domain.LoginUser;
import xyz.kuailemao.domain.entity.Permission;
import xyz.kuailemao.domain.entity.Role;
import xyz.kuailemao.domain.entity.User;
import xyz.kuailemao.mapper.PermissionMapper;
import xyz.kuailemao.mapper.RoleMapper;
import xyz.kuailemao.mapper.UserMapper;
import xyz.kuailemao.utils.JwtUtils;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class JwtAuthorizeFilter extends OncePerRequestFilter {

    private final JwtUtils jwtUtils;
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final PermissionMapper permissionMapper;
    // 创建过滤器时，把它需要的两个工具传进来
    public JwtAuthorizeFilter(JwtUtils jwtUtils, UserMapper userMapper, RoleMapper roleMapper, PermissionMapper permissionMapper) {
        this.jwtUtils = jwtUtils;
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.permissionMapper = permissionMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        // 1. 读取请求头
        String authorization = request.getHeader("Authorization");

        // 没有携带 Bearer 凭证，就继续以未登录身份处理
        if (authorization == null
                || !authorization.startsWith("Bearer ")) {

            filterChain.doFilter(request, response);
            return;
        }

        // 2. 去掉前面的 "Bearer "，它共占7个字符
        String token = authorization.substring(7).trim();

        // 3. 校验 token，获取用户编号
        Long userId;

        try {
            userId = jwtUtils.parseTokenAndGetUserId(token);
        } catch (JWTVerificationException | IllegalArgumentException e) {
            // 凭证无效，不建立登录身份
            filterChain.doFilter(request, response);
            return;
        }

        // 4. 根据编号查询用户
        User user = userMapper.selectById(userId);

        LoginUser loginUser = new LoginUser();
        loginUser.setUser(user);
        // 用户不存在、已删除或者被禁用，不能建立登录身份
        if (!loginUser.isEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }
        //查询权限
        List<Role> roles = roleMapper.selectRolesByUserId(userId);
        Set<String> permissionKeys = new HashSet<>();
        for (Role role : roles) {
            List<Permission> permissions = permissionMapper.selectPermissionsByRoleId(role.getId());
            for (Permission permission : permissions) {
                String key = permission.getPermissionKey();

                if (key != null && !key.isBlank()) {
                    permissionKeys.add(key);
                }
            }
        }
        loginUser.setPermissions(new ArrayList<>(permissionKeys));

        // 5. 创建一个“已认证”的身份对象
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        loginUser,
                        null,
                        loginUser.getAuthorities()
                );

        // 6. 保存本次请求的登录身份
        SecurityContext context =
                SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        // 7. 继续交给后面的过滤器，最终进入 Controller
        filterChain.doFilter(request, response);
    }
}