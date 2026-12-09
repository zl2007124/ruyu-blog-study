package xyz.kuailemao.controller;

import org.junit.jupiter.api.BeforeEach;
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
import xyz.kuailemao.utils.JwtUtils;
import java.util.List;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 实际Security规则与JWT过滤器；不修改真实账号权限，不连接数据库。 */
@WebMvcTest(controllers = {TagController.class, CategoryController.class, ArticleBrowseController.class},
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE,
                classes = {WebConfig.class, AccessLimitInterceptor.class}))
@Import(SecurityConfiguration.class)
class ManagementSecurityTest {
    @Autowired private MockMvc mvc;
    @MockBean private TagService tagService;
    @MockBean private CategoryService categoryService;
    @MockBean private ArticleBrowseService browseService;
    @MockBean private JwtUtils jwtUtils;
    @MockBean private UserMapper userMapper;
    @MockBean private RoleMapper roleMapper;
    @MockBean private PermissionMapper permissionMapper;

    @BeforeEach
    void loginWithoutPermissions() {
        when(jwtUtils.parseTokenAndGetUserId("valid")).thenReturn(1L);
        User user = new User();
        user.setId(1L);
        user.setUsername("security-test");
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
        mvc.perform(request(HttpMethod.valueOf(method), path)).andExpect(status().isForbidden());
        mvc.perform(request(HttpMethod.valueOf(method), path)
                .header("Authorization", "Bearer valid")).andExpect(status().isForbidden());
        verifyNoInteractions(tagService, categoryService);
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
        mvc.perform(request(HttpMethod.valueOf(method), path).header("Authorization", "Bearer valid")
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
    }

    @ParameterizedTest
    @CsvSource({"/tag/list", "/category/list", "/article/hot", "/article/random",
            "/article/recommend", "/article/archive", "/article/related/1/2"})
    void publicQueriesRemainAnonymous(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isOk());
    }
}
