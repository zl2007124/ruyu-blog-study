package xyz.kuailemao.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import xyz.kuailemao.config.SecurityConfiguration;
import xyz.kuailemao.config.WebConfig;
import xyz.kuailemao.domain.entity.Permission;
import xyz.kuailemao.domain.entity.Role;
import xyz.kuailemao.domain.entity.User;
import xyz.kuailemao.mapper.PermissionMapper;
import xyz.kuailemao.mapper.RoleMapper;
import xyz.kuailemao.mapper.UserMapper;
import xyz.kuailemao.interceptor.AccessLimitInterceptor;
import xyz.kuailemao.service.ArticleBrowseService;
import xyz.kuailemao.service.CategoryService;
import xyz.kuailemao.service.TagService;
import xyz.kuailemao.service.TokenBlacklistService;
import xyz.kuailemao.utils.JwtUtils;
import java.util.List;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 使用测试专用密钥和真实 JWT 过滤器，模拟数据库和黑名单。 */
@WebMvcTest(controllers = {TagController.class, CategoryController.class, ArticleBrowseController.class},
        properties = {"jwt.key=${random.uuid}", "jwt.expire=1"},
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE,
                classes = {WebConfig.class, AccessLimitInterceptor.class}))
@Import({SecurityConfiguration.class, JwtUtils.class})
class ManagementSecurityTest {
    @Autowired private MockMvc mvc;
    @MockBean private TagService tagService;
    @MockBean private CategoryService categoryService;
    @MockBean private ArticleBrowseService browseService;
    @Autowired private JwtUtils jwtUtils;
    @MockBean private TokenBlacklistService tokenBlacklistService;
    @MockBean private UserMapper userMapper;
    @MockBean private RoleMapper roleMapper;
    @MockBean private PermissionMapper permissionMapper;
    private String token;

    @BeforeEach
    void loginWithoutPermissions() {
        token = jwtUtils.createToken(1L, "security-test", 1);
        User user = new User();
        user.setId(1L);
        user.setUsername("security-test");
        user.setTokenVersion(1);
        user.setIsDisable(0);
        user.setIsDeleted(0);
        when(userMapper.selectById(1L)).thenReturn(user);
        when(roleMapper.selectRolesByUserId(1L)).thenReturn(List.of());
    }

    @ParameterizedTest
    @CsvSource({"PUT,/category/back/add", "POST,/category/back/update", "DELETE,/category/back/delete",
            "GET,/category/back/get/1", "GET,/tag/back/list", "GET,/tag/back/get/1",
            "POST,/tag/back/search", "PUT,/tag", "PUT,/tag/back/add",
            "POST,/tag/back/update", "DELETE,/tag/back/delete"})
    void anonymousAndUnprivilegedRequestsAreRejected(String method, String path) throws Exception {
        mvc.perform(request(HttpMethod.valueOf(method), path)).andExpect(status().isUnauthorized());
        mvc.perform(request(HttpMethod.valueOf(method), path)
                .header("Authorization", "Bearer " + token)).andExpect(status().isForbidden());
        verifyNoInteractions(tagService, categoryService);
    }

    @Test
    void revokedTokenIsRejectedBeforeUserLookup() throws Exception {
        String tokenId = jwtUtils.verifyToken(token).getId();
        when(tokenBlacklistService.isRevoked(tokenId)).thenReturn(true);
        mvc.perform(get("/tag/back/list").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(userMapper, tagService);
    }

    @Test
    void oldTokenVersionIsRejectedBeforeRoleLookup() throws Exception {
        String oldToken = jwtUtils.createToken(1L, "security-test", 0);
        mvc.perform(get("/tag/back/list").header("Authorization", "Bearer " + oldToken))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(roleMapper, tagService);
    }

    @ParameterizedTest
    @CsvSource({"PUT,/category/back/add,blog:category:add", "POST,/category/back/update,blog:category:update",
            "DELETE,/category/back/delete,blog:category:delete", "GET,/category/back/get/1,blog:category:search",
            "GET,/tag/back/list,blog:tag:list", "GET,/tag/back/get/1,blog:tag:search",
            "POST,/tag/back/search,blog:tag:search", "PUT,/tag,blog:tag:add",
            "PUT,/tag/back/add,blog:tag:add", "POST,/tag/back/update,blog:tag:update",
            "DELETE,/tag/back/delete,blog:tag:delete"})
    void matchingPermissionAllowsRequest(String method, String path, String key) throws Exception {
        Role role = new Role();
        role.setId(1L);
        Permission permission = new Permission();
        permission.setPermissionKey(key);
        when(roleMapper.selectRolesByUserId(1L)).thenReturn(List.of(role));
        when(permissionMapper.selectPermissionsByRoleId(1L)).thenReturn(List.of(permission));
        String body = "DELETE".equals(method) ? "[1]"
                : "{\"id\":1,\"tagName\":\"学习标签\",\"categoryName\":\"学习分类\"}";
        mvc.perform(request(HttpMethod.valueOf(method), path).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
    }

    @ParameterizedTest
    @CsvSource({"/tag/list", "/category/list", "/article/hot", "/article/random",
            "/article/recommend", "/article/archive", "/article/related/1/2"})
    void publicQueriesRemainAnonymous(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isOk());
    }
}
