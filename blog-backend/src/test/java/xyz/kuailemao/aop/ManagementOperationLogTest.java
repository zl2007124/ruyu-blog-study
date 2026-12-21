package xyz.kuailemao.aop;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import xyz.kuailemao.controller.*;
import xyz.kuailemao.domain.entity.OperationLog;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.mapper.CommentMapper;
import xyz.kuailemao.mapper.OperationLogMapper;
import xyz.kuailemao.service.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 使用真实路由和切面，模拟业务层与日志表。权限由单独的安全测试覆盖。 */
@SpringJUnitWebConfig(ManagementOperationLogTest.Config.class)
class ManagementOperationLogTest {
    @TestConfiguration
    @EnableWebMvc
    @EnableAspectJAutoProxy(proxyTargetClass = true)
    @Import({LogAspect.class, ArticleController.class, CategoryController.class, TagController.class,
            CommentController.class, UserRoleController.class, RolePermissionController.class})
    static class Config {}

    @MockBean private OperationLogMapper logs;
    @MockBean private ArticleService articles;
    @MockBean private CategoryService categories;
    @MockBean private TagService tags;
    @MockBean private CommentService comments;
    @MockBean private CommentMapper commentMapper;
    @MockBean private UserRoleService userRoles;
    @MockBean private RolePermissionService rolePermissions;
    private MockMvc mvc;

    @BeforeEach
    void setUp(@Autowired WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        when(logs.insert(any(OperationLog.class))).thenReturn(1);
        ResponseResult<Void> success = ResponseResult.success();
        when(articles.addArticle(any())).thenReturn(success);
        when(articles.updateArticle(any())).thenReturn(success);
        when(articles.deleteArticle(anyLong())).thenReturn(success);
        when(articles.updateArticleTop(any())).thenReturn(success);
        when(articles.updateArticleStatus(any())).thenReturn(success);
        when(categories.addCategory(any())).thenReturn(success);
        when(categories.updateCategory(any())).thenReturn(success);
        when(categories.deleteCategoryByIds(any())).thenReturn(success);
        when(comments.auditComment(any())).thenReturn(success);
        when(comments.deleteCommentAsAdmin(anyLong())).thenReturn(success);
        when(userRoles.assignUserRoles(any())).thenReturn(success);
        when(rolePermissions.assignRolePermissions(any())).thenReturn(success);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', nullValues = "-", textBlock = """
            POST|/article|{"articleTitle":"private-marker","articleContent":"private-marker","articleCover":"private-marker","categoryId":4,"articleType":1,"status":1}|新增文章|分类编号 4，目标状态为公开
            PUT|/article|{"id":7,"articleTitle":"private-marker","articleContent":"private-marker","status":3}|修改文章|文章编号 7，目标状态为草稿
            DELETE|/article/7|{}|删除文章|文章编号 7
            POST|/article/back/top|{"id":7,"isTop":0}|修改文章置顶状态|文章编号 7，申请取消置顶
            POST|/article/back/top|{"id":7,"isTop":1}|修改文章置顶状态|文章编号 7，申请置顶
            POST|/article/back/status|{"id":7,"status":2}|修改文章状态|文章编号 7，目标状态为私密
            PUT|/category/back/add|{"id":987654,"categoryName":"private-marker"}|新增分类|-
            POST|/category/back/update|{"id":3,"categoryName":"private-marker"}|修改分类|分类编号 3
            DELETE|/category/back/delete|[1,2]|删除分类|提交删除分类数 2，编号 1、2
            PUT|/tag|{"id":987654,"tagName":"private-marker"}|新增标签|-
            PUT|/tag/back/add|{"id":987654,"tagName":"private-marker"}|新增标签|-
            POST|/tag/back/update|{"id":3,"tagName":"private-marker"}|修改标签|标签编号 3
            DELETE|/tag/back/delete|[9223372036854775807,9223372036854775806,9223372036854775805,987654]|删除标签|提交删除标签数 4，前 3 个编号 9223372036854775807、9223372036854775806、9223372036854775805
            POST|/comment/back/audit|{"id":9,"isCheck":1}|审核评论|评论编号 9，目标状态为审核通过
            POST|/comment/back/audit|{"id":9,"isCheck":0}|审核评论|评论编号 9，目标状态为未审核
            DELETE|/comment/back/delete/9|{}|后台删除评论|评论编号 9
            POST|/user/role/assign|{"userId":10,"roleIds":[987654,88888]}|分配用户角色|用户编号 10，提交角色数 2
            POST|/role/permission/assign|{"roleId":2,"permissionIds":[987654]}|分配角色权限|角色编号 2，提交权限数 1
            POST|/role/permission/assign|{"roleId":2,"permissionIds":[]}|分配角色权限|角色编号 2，提交权限数 0
            """)
    void recordsOneSafeSummary(String verb, String path, String body, String operation, String description)
            throws Exception {
        mvc.perform(request(HttpMethod.valueOf(verb), path).contentType(MediaType.APPLICATION_JSON)
                .content(body).queryParam("token", "private-marker")
                .header("Authorization", "Bearer private-marker"))
                .andExpect(status().isOk());

        var record = ArgumentCaptor.forClass(OperationLog.class);
        verify(logs).insert(record.capture());
        OperationLog entry = record.getValue();
        assertEquals(operation, entry.getOperation());
        assertEquals(0, entry.getState());
        assertEquals(path.replaceAll("/(7|9)$", "/{id}"), entry.getReqAddress());
        assertEquals(description, entry.getDescription());
        assertTrue(description == null || description.length() <= 100);
        assertNull(entry.getReqParameter());
        assertNull(entry.getReturnParameter());
        assertFalse(entry.toString().contains("private-marker"));
        assertFalse(entry.toString().contains("987654"));
    }

    @Test
    void postSearchDoesNotWriteOperationLog() throws Exception {
        mvc.perform(post("/tag/back/search").contentType(MediaType.APPLICATION_JSON)
                .content("{\"tagName\":\"private-marker\"}")).andExpect(status().isOk());
        verifyNoInteractions(logs);
    }
}
