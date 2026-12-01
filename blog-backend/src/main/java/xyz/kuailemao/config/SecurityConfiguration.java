package xyz.kuailemao.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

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

    /**
     * 过滤链配置
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        // 当前学习阶段：允许匿名测试分类列表、按 ID 查询分类和接口文档。
        // 这里不能直接抛 TODO 异常，否则 Spring 创建组件时整个应用都会启动失败。
        http.authorizeHttpRequests(rules -> rules
                .requestMatchers(HttpMethod.GET, "/category/list", "/category/back/get/*", "/doc.html",
                        "/webjars/**", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .requestMatchers(HttpMethod.PUT, "/category/back/add").permitAll()
                .requestMatchers(HttpMethod.POST, "/category/back/update").permitAll()
                .requestMatchers(HttpMethod.DELETE, "/category/back/delete").permitAll()
                .requestMatchers(HttpMethod.GET, "/article/list").permitAll()
                .requestMatchers(HttpMethod.GET, "/article/{id}").permitAll()
                .requestMatchers(HttpMethod.POST, "/article").permitAll()
                .requestMatchers(HttpMethod.POST, "/auth/login").permitAll()
                .anyRequest().denyAll());


        http.csrf(csrf -> csrf
                        .ignoringRequestMatchers(
                                "/category/back/add",
                                "/category/back/update",
                                "/category/back/delete",
                                "/article",
                                "/auth/login"
                        )
                );


        // TODO: Day 7 实现完整的登录、JWT 和 RBAC，再逐步配置其他接口的权限。
        return http.build();
    }
}
