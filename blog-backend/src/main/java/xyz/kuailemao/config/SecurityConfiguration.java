package xyz.kuailemao.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.authorization.AuthorizationManagers;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.enums.RespEnum;
import xyz.kuailemao.filter.JwtAuthorizeFilter;
import xyz.kuailemao.mapper.PermissionMapper;
import xyz.kuailemao.mapper.RoleMapper;
import xyz.kuailemao.mapper.UserMapper;
import xyz.kuailemao.service.TokenBlacklistService;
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

    @Resource
    private TokenBlacklistService tokenBlacklistService;

    @Resource
    private ObjectMapper objectMapper;
    /**
     * 过滤链配置
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        // 前台查询公开，后台读写要求对应权限，不能再匿名修改分类。
        http.authorizeHttpRequests(rules -> rules
                .requestMatchers(HttpMethod.GET, "/category/list", "/tag/list", "/doc.html",
                        "/webjars/**", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/category/back/get/*").hasAuthority("blog:category:search")
                .requestMatchers(HttpMethod.PUT, "/category/back/add").hasAuthority("blog:category:add")
                .requestMatchers(HttpMethod.POST, "/category/back/update").hasAuthority("blog:category:update")
                .requestMatchers(HttpMethod.DELETE, "/category/back/delete").hasAuthority("blog:category:delete")
                .requestMatchers(HttpMethod.GET, "/tag/back/list").hasAuthority("blog:tag:list")
                .requestMatchers(HttpMethod.GET, "/tag/back/get/*").hasAuthority("blog:tag:search")
                .requestMatchers(HttpMethod.POST, "/tag/back/search").hasAuthority("blog:tag:search")
                .requestMatchers(HttpMethod.PUT, "/tag", "/tag/back/add").hasAuthority("blog:tag:add")
                .requestMatchers(HttpMethod.POST, "/tag/back/update").hasAuthority("blog:tag:update")
                .requestMatchers(HttpMethod.DELETE, "/tag/back/delete").hasAuthority("blog:tag:delete")
                .requestMatchers(HttpMethod.GET, "/article/hot", "/article/recommend", "/article/random",
                        "/article/archive", "/article/related/*/*").permitAll()
                .requestMatchers(HttpMethod.GET, "/article/list").permitAll()
                .requestMatchers(HttpMethod.GET, "/article/{id}").permitAll()
                .requestMatchers(HttpMethod.POST, "/article/back/list").hasAuthority("blog:article:list")
                .requestMatchers(HttpMethod.GET, "/article/back/edit/*").hasAuthority("blog:article:update")
                .requestMatchers(HttpMethod.POST, "/article").hasAuthority("system:article:add")
                .requestMatchers(HttpMethod.POST, "/auth/login").permitAll()
                .requestMatchers(HttpMethod.PUT, "/article")
                .hasAuthority("blog:article:update")
                .requestMatchers(HttpMethod.DELETE, "/article/{id}")
                .hasAuthority("blog:article:delete")
                .requestMatchers(HttpMethod.POST, "/comment").authenticated()
                .requestMatchers(HttpMethod.DELETE, "/comment/own/*").authenticated()
                .requestMatchers(HttpMethod.GET, "/comment/list").permitAll()
                .requestMatchers(HttpMethod.POST, "/comment/back/audit").hasAuthority("blog:comment:audit")
                .requestMatchers(HttpMethod.POST, "/file/upload").authenticated()
                .requestMatchers(HttpMethod.GET, "/user/auth/info").authenticated()
                .requestMatchers(HttpMethod.POST, "/user/auth/update").authenticated()
                .requestMatchers(HttpMethod.POST, "/user/auth/avatar").authenticated()
                .requestMatchers(HttpMethod.POST, "/auth/email/code").permitAll()
                .requestMatchers(HttpMethod.POST, "/auth/register").permitAll()
                .requestMatchers(HttpMethod.POST, "/auth/logout").authenticated()
                .requestMatchers(HttpMethod.POST, "/user/auth/password").authenticated()
                .requestMatchers(
                        HttpMethod.POST,
                        "/auth/password/code",
                        "/auth/password/reset"
                ).permitAll()
                .requestMatchers(
                        HttpMethod.POST,
                        "/article/back/top",
                        "/article/back/status"
                ).hasAuthority("blog:article:update")
                .requestMatchers(HttpMethod.POST, "/comment/back/list")
                .hasAuthority("blog:comment:list")
                .requestMatchers(HttpMethod.GET, "/comment/reply/list").permitAll()
                .requestMatchers(HttpMethod.DELETE, "/comment/back/delete/*")
                .hasAuthority("blog:comment:delete")
                .requestMatchers(HttpMethod.POST, "/like/article/*")
                .authenticated()
                .requestMatchers(HttpMethod.DELETE, "/like/article/*")
                .authenticated()
                .requestMatchers(HttpMethod.GET, "/like/article/*")
                .authenticated()
                .requestMatchers(HttpMethod.POST, "/favorite/article/*")
                .authenticated()
                .requestMatchers(HttpMethod.DELETE, "/favorite/article/*")
                .authenticated()
                .requestMatchers(HttpMethod.GET, "/favorite/article/*")
                .authenticated()
                .requestMatchers(HttpMethod.GET, "/favorite/mine")
                .authenticated()
                // 登录用户只查自己的路由，具体菜单由 Service 根据有效角色筛选。
                .requestMatchers(HttpMethod.GET, "/menu/router/list/0").authenticated()
                .requestMatchers(HttpMethod.GET, "/role/list")
                .hasAuthority("system:role:list")
                .requestMatchers(HttpMethod.POST, "/role/update/status")
                .hasAuthority("system:role:status:update")
                .requestMatchers(HttpMethod.GET, "/user/role/ids/*")
                .hasAuthority("system:role:user:list")
                .requestMatchers(HttpMethod.POST, "/user/role/assign")
                .access(AuthorizationManagers.allOf(
                        AuthorityAuthorizationManager.hasAuthority("system:user:role:add"),
                        AuthorityAuthorizationManager.hasAuthority("system:user:role:delete")
                ))
                .requestMatchers(HttpMethod.GET, "/role/permission/list", "/role/permission/ids/*")
                .hasAuthority("system:permission:list")
                .requestMatchers(HttpMethod.POST, "/role/permission/assign")
                .access(AuthorizationManagers.allOf(
                        AuthorityAuthorizationManager.hasAuthority("system:permission:role:add"),
                        AuthorityAuthorizationManager.hasAuthority("system:permission:role:delete")
                ))
                .anyRequest().denyAll());


        http.csrf(csrf -> csrf
                        .ignoringRequestMatchers(
                                "/category/back/add",
                                "/category/back/update",
                                "/category/back/delete",
                                "/tag",
                                "/tag/back/**",
                                "/article",
                                "/article/*",
                                "/article/back/list",
                                "/auth/login",
                                "/comment",
                                "/comment/own/*",
                                "/file/upload",
                                "/user/auth/update",
                                "/user/auth/avatar",
                                "/auth/email/code",
                                "/auth/register",
                                "/auth/logout",
                                "/user/auth/password",
                                "/auth/password/code",
                                "/auth/password/reset",
                                "/article/back/top",
                                "/article/back/status",
                                "/comment/back/audit",
                                "/comment/back/list",
                                "/comment/back/delete/*",
                                "/like/article/*",
                                "/favorite/article/*",
                                "/role/update/status",
                                "/user/role/assign",
                                "/role/permission/assign"
                        )
                );
      // 每次请求都根据 token 认证，不依赖 Session 保存登录身份
        http.sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        http.exceptionHandling(configurer -> configurer
                .authenticationEntryPoint((request, response, exception) -> {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType("application/json;charset=UTF-8");

                    ResponseResult<Void> result = ResponseResult.failure(
                            RespEnum.NOT_LOGIN.getCode(),
                            "登录状态无效，请重新登录"
                    );

                    objectMapper.writeValue(response.getWriter(), result);
                })
                .accessDeniedHandler((request, response, exception) -> {
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    response.setContentType("application/json;charset=UTF-8");

                    ResponseResult<Void> result = ResponseResult.failure(
                            RespEnum.NO_PERMISSION.getCode(),
                            "没有权限执行此操作"
                    );

                    objectMapper.writeValue(response.getWriter(), result);
                })
        );

      // 创建 JWT 过滤器
        JwtAuthorizeFilter jwtFilter =
                new JwtAuthorizeFilter(jwtUtils, userMapper, roleMapper, permissionMapper, tokenBlacklistService);

        // 在后续身份和权限检查之前，先执行 JWT 身份认证
        http.addFilterBefore(
                jwtFilter,
                UsernamePasswordAuthenticationFilter.class
        );
        return http.build();
    }
}
