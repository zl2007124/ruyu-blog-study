package xyz.kuailemao.config;

import jakarta.annotation.Resource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import xyz.kuailemao.filter.JwtAuthorizeFilter;
import xyz.kuailemao.mapper.PermissionMapper;
import xyz.kuailemao.mapper.RoleMapper;
import xyz.kuailemao.mapper.UserMapper;
import xyz.kuailemao.utils.JwtUtils;

/**
 * Spring Security 配置（核心，Day 7 实现）。
 *
 * 需要实现：
 * 1. SecurityFilterChain 过滤链：哪些路径放行（登录、注册、公开文章），哪些要认证
 * 2. 把自定义的 JwtAuthorizeFilter 加进过滤链
 * 3. PasswordEncoder（BCrypt）
 * 4. 关闭 CSRF（前后端分离 + JWT 场景）
 * 5. 无状态 session（STATELESS）
 *
 * 学习点：
 * - Spring Security 6 用 Lambda 风格配置过滤链
 * - permitAll() / authenticated() / hasRole() 的区别
 */
@Configuration
public class SecurityConfiguration {

    /**
     * 密码加密器：BCrypt（存密码、校验密码都用它）
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
    @Resource
    private JwtUtils jwtUtils;

    @Resource
    private UserMapper userMapper;
    @Resource
    private RoleMapper roleMapper;

    @Resource
    private PermissionMapper permissionMapper;
    /**
     * 过滤链配置
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        // 当前学习阶段：允许匿名测试分类列表、按 ID 查询分类和接口文档。
        http.authorizeHttpRequests(rules -> rules
                .requestMatchers(HttpMethod.GET, "/category/list", "/category/back/get/*", "/doc.html",
                        "/webjars/**", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .requestMatchers(HttpMethod.PUT, "/category/back/add").permitAll()
                .requestMatchers(HttpMethod.POST, "/category/back/update").permitAll()
                .requestMatchers(HttpMethod.DELETE, "/category/back/delete").permitAll()
                .requestMatchers(HttpMethod.GET, "/article/list").permitAll()
                .requestMatchers(HttpMethod.GET, "/article/{id}").permitAll()
                .requestMatchers(HttpMethod.POST, "/article").hasAuthority("system:article:add")
                .requestMatchers(HttpMethod.POST, "/auth/login").permitAll()
                .requestMatchers(HttpMethod.PUT, "/article")
                .hasAuthority("blog:article:update")
                .requestMatchers(HttpMethod.DELETE, "/article/{id}")
                .hasAuthority("blog:article:delete")
                .requestMatchers(HttpMethod.POST, "/comment").authenticated()
                .requestMatchers(HttpMethod.GET, "/comment/list").permitAll()
                .requestMatchers(HttpMethod.POST, "/file/upload").authenticated()
                .anyRequest().denyAll());


        http.csrf(csrf -> csrf
                        .ignoringRequestMatchers(
                                "/category/back/add",
                                "/category/back/update",
                                "/category/back/delete",
                                "/article",
                                "/article/*",
                                "/auth/login",
                                "/comment",
                                "/file/upload"
                        )
                );
      // 每次请求都根据 token 认证，不依赖 Session 保存登录身份
        http.sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS));

      // 创建 JWT 过滤器
        JwtAuthorizeFilter jwtFilter =
                new JwtAuthorizeFilter(jwtUtils, userMapper, roleMapper, permissionMapper);

        // 在后续身份和权限检查之前，先执行 JWT 身份认证
        http.addFilterBefore(
                jwtFilter,
                UsernamePasswordAuthenticationFilter.class
        );
        return http.build();
    }
}
