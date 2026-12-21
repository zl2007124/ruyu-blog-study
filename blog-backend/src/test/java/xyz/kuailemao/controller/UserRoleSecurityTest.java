package xyz.kuailemao.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import xyz.kuailemao.config.SecurityConfiguration;
import xyz.kuailemao.mapper.PermissionMapper;
import xyz.kuailemao.mapper.RoleMapper;
import xyz.kuailemao.mapper.UserMapper;
import xyz.kuailemao.service.TokenBlacklistService;
import xyz.kuailemao.utils.JwtUtils;

import java.lang.reflect.Proxy;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 加载真实SecurityConfiguration，以请求属性中的测试身份走过滤链；
 * 不签发JWT，不连接数据库/Redis，不执行任何真实授权操作。
 */
class UserRoleSecurityTest {
    private static AnnotationConfigWebApplicationContext context;
    private static FilterChainProxy filter;

    @BeforeAll
    static void setup() {
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        // 注册测试依赖，不扫描应用的MQ、Redis和数据库配置。
        context.addBeanFactoryPostProcessor(factory -> {
            factory.registerSingleton("jwtUtils", new JwtUtils());
            factory.registerSingleton("tokenBlacklistService", new TokenBlacklistService());
            factory.registerSingleton("objectMapper", new ObjectMapper());
            factory.registerSingleton("userMapper", unusedMapper(UserMapper.class));
            factory.registerSingleton("roleMapper", unusedMapper(RoleMapper.class));
            factory.registerSingleton("permissionMapper", unusedMapper(PermissionMapper.class));
        });
        context.register(TestConfiguration.class);
        context.refresh();
        filter = context.getBean("springSecurityFilterChain", FilterChainProxy.class);
    }

    @AfterAll
    static void cleanup() {
        SecurityContextHolder.clearContext();
        if (context != null) {
            context.close();
        }
    }

    @Test
    void anonymousIsRejected() throws Exception {
        assertEquals(401, request("POST", null));
    }

    @Test
    void loggedInWithoutPermissionsIsRejected() throws Exception {
        assertEquals(403, request("POST", new String[]{}));
    }

    @Test
    void addPermissionAloneIsInsufficient() throws Exception {
        assertEquals(403, request("POST", new String[]{"system:user:role:add"}));
    }

    @Test
    void deletePermissionAloneIsInsufficient() throws Exception {
        assertEquals(403, request("POST", new String[]{"system:user:role:delete"}));
    }

    @Test
    void bothPermissionsAllowPostWithoutCsrfToken() throws Exception {
        assertEquals(204, request("POST", new String[]{"system:user:role:add", "system:user:role:delete"}));
    }

    @Test
    void permissionDoesNotOpenUnconfiguredHttpMethods() throws Exception {
        assertEquals(403, request("GET", new String[]{"system:user:role:add", "system:user:role:delete"}));
    }

    private int request(String method, String[] permissions) throws Exception {
        return request(method, "/user/role/assign", permissions);
    }

    @Test
    void roleQueryRejectsAnonymous() throws Exception {
        assertEquals(401, request("GET", "/user/role/ids/10", null));
    }

    @Test
    void roleQueryRejectsLoggedInUserWithoutPermission() throws Exception {
        assertEquals(403, request("GET", "/user/role/ids/10", new String[]{}));
    }

    @Test
    void roleQueryDoesNotAcceptUnrelatedRoleListPermission() throws Exception {
        assertEquals(403, request("GET", "/user/role/ids/10", new String[]{"system:role:list"}));
    }

    @Test
    void roleQueryAcceptsItsReadPermission() throws Exception {
        assertEquals(204, request("GET", "/user/role/ids/10", new String[]{"system:role:user:list"}));
    }

    @Test
    void queryPermissionDoesNotAllowChangingBindings() throws Exception {
        assertEquals(403, request("POST", "/user/role/assign", new String[]{"system:role:user:list"}));
    }

    @Test
    void currentUserMenuRequiresLoginOnly() throws Exception {
        assertEquals(401, request("GET", "/menu/router/list/0", null));
        assertEquals(204, request("GET", "/menu/router/list/0", new String[]{}));
    }

    @Test
    void currentUserMenuDoesNotOpenOtherMenuRoutes() throws Exception {
        String[] permissions = {"system:menu:list"};
        assertEquals(403, request("GET", "/menu/router/list/1", permissions));
        assertEquals(403, request("GET", "/menu/list/1", permissions));
        assertEquals(403, request("POST", "/menu/router/list/0", permissions));
    }

    @Test
    void rolePermissionQueriesRequirePermissionListAuthority() throws Exception {
        for (String path : new String[]{"/role/permission/list", "/role/permission/ids/2"}) {
            assertEquals(401, request("GET", path, null));
            assertEquals(403, request("GET", path, new String[]{}));
            assertEquals(403, request("GET", path, new String[]{"system:role:list"}));
            assertEquals(204, request("GET", path, new String[]{"system:permission:list"}));
        }
    }

    @Test
    void rolePermissionSaveRequiresBothAddAndDeleteAuthorities() throws Exception {
        String path = "/role/permission/assign";
        assertEquals(401, request("POST", path, null));
        assertEquals(403, request("POST", path, new String[]{}));
        assertEquals(403, request("POST", path, new String[]{"system:permission:list"}));
        assertEquals(403, request("POST", path, new String[]{"system:permission:role:add"}));
        assertEquals(403, request("POST", path, new String[]{"system:permission:role:delete"}));
        assertEquals(204, request("POST", path,
                new String[]{"system:permission:role:add", "system:permission:role:delete"}));
    }

    private int request(String method, String path, String[] permissions) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(
                context.getServletContext(), method, path);
        request.setServletPath(path);
        MockHttpServletResponse response = new MockHttpServletResponse();
        if (permissions != null) {
            var authentication = new UsernamePasswordAuthenticationToken("test-operator", null,
                    Arrays.stream(permissions).map(SimpleGrantedAuthority::new).toList());
            var securityContext = SecurityContextHolder.createEmptyContext();
            securityContext.setAuthentication(authentication);
            request.setAttribute(RequestAttributeSecurityContextRepository.DEFAULT_REQUEST_ATTR_NAME, securityContext);
        }
        filter.doFilter(request, response, (req, res) -> response.setStatus(204));
        return response.getStatus();
    }

    @SuppressWarnings("unchecked")
    private static <T> T unusedMapper(Class<T> type) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, method, args) -> {
                    throw new AssertionError("Security-only test must not query a mapper");
                });
    }

    @Configuration
    @EnableWebSecurity
    @EnableWebMvc
    @Import(SecurityConfiguration.class)
    static class TestConfiguration {
    }
}
