package xyz.kuailemao.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import org.apache.ibatis.logging.nologging.NoLoggingImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import xyz.kuailemao.domain.DTO.RolePermissionAssignDTO;
import xyz.kuailemao.domain.entity.Permission;
import xyz.kuailemao.domain.entity.RolePermission;
import xyz.kuailemao.exceptions.BusinessException;
import xyz.kuailemao.mapper.PermissionMapper;
import xyz.kuailemao.mapper.RoleMapper;
import xyz.kuailemao.mapper.RolePermissionMapper;
import xyz.kuailemao.service.RolePermissionService;
import xyz.kuailemao.utils.SecurityUtils;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 真实MyBatis/MySQL及Spring事务。仅写连接内的同名TEMPORARY表，
 * 不复制原记录、不运行应用/MQ/Redis、不修改真实角色或权限。
 */
@EnabledIfEnvironmentVariable(named = "RUYU_ROLE_TEST_URL", matches = ".+")
class RolePermissionServiceDatabaseTest {
    private Connection connection;
    private RolePermissionService service;
    private RolePermissionServiceImpl target;
    private RolePermissionMapper mapper;
    private Long operatorId = 1L;

    @BeforeEach
    void setup() throws Exception {
        String url = System.getenv("RUYU_ROLE_TEST_URL");
        assertTrue(url.startsWith("jdbc:mysql://localhost:")
                || url.startsWith("jdbc:mysql://127.0.0.1:"));
        connection = DriverManager.getConnection(url,
                System.getenv("RUYU_ROLE_TEST_USER"), System.getenv("RUYU_ROLE_TEST_PASSWORD"));
        assertEquals("blog", connection.getCatalog());
        connection.setAutoCommit(true);
        cloneTemporary("sys_role");
        cloneTemporary("sys_permission");
        cloneTemporary("sys_role_permission");
        execute("INSERT INTO sys_role(id,role_name,role_key,status,order_num,create_time,update_time,is_deleted) VALUES "
                + "(1,'admin','ADMIN',0,0,NOW(),NOW(),0),"
                + "(2,'editor','EDITOR',0,1,NOW(),NOW(),0),"
                + "(3,'other','OTHER',0,2,NOW(),NOW(),0),"
                + "(45,'disabled','DISABLED',1,3,NOW(),NOW(),0),"
                + "(60,'empty','EMPTY',0,4,NOW(),NOW(),0),"
                + "(99,'deleted','DELETED',0,5,NOW(),NOW(),1)");
        execute("INSERT INTO sys_permission(id,permission_desc,permission_key,menu_id,create_time,update_time,is_deleted) VALUES "
                + "(11,'first','test:first',1,NOW(),NOW(),0),"
                + "(20,'second','test:second',1,NOW(),NOW(),0),"
                + "(30,'third','test:third',1,NOW(),NOW(),0),"
                + "(99,'deleted','test:deleted',1,NOW(),NOW(),1)");
        execute("INSERT INTO sys_role_permission(id,role_id,permission_id) VALUES "
                + "(101,2,11),(102,2,20),(201,1,11),(777,3,20)");

        SingleConnectionDataSource dataSource = new SingleConnectionDataSource(connection, true);
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.setMapUnderscoreToCamelCase(true);
        configuration.setLogImpl(NoLoggingImpl.class);
        MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        factory.setConfiguration(configuration);
        var sessionFactory = factory.getObject();
        assertNotNull(sessionFactory);
        sessionFactory.getConfiguration().addMapper(RoleMapper.class);
        sessionFactory.getConfiguration().addMapper(PermissionMapper.class);
        sessionFactory.getConfiguration().addMapper(RolePermissionMapper.class);
        SqlSessionTemplate template = new SqlSessionTemplate(sessionFactory);
        mapper = template.getMapper(RolePermissionMapper.class);

        target = new RolePermissionServiceImpl();
        ReflectionTestUtils.setField(target, "roleMapper", template.getMapper(RoleMapper.class));
        ReflectionTestUtils.setField(target, "permissionMapper", template.getMapper(PermissionMapper.class));
        ReflectionTestUtils.setField(target, "rolePermissionMapper", mapper);
        ReflectionTestUtils.setField(target, "securityUtils", new SecurityUtils() {
            @Override
            public Long getCurrentUserId() {
                return operatorId;
            }
        });
        ProxyFactory proxy = new ProxyFactory(target);
        proxy.setInterfaces(RolePermissionService.class);
        proxy.addAdvice(new TransactionInterceptor(new DataSourceTransactionManager(dataSource),
                new AnnotationTransactionAttributeSource()));
        service = (RolePermissionService) proxy.getProxy();
    }

    @AfterEach
    void cleanup() throws Exception {
        if (connection != null) {
            connection.close();
        }
    }

    @Test
    void replacementStoresExactlyRequestedPermissionsAndLeavesOtherRolesUntouched() throws Exception {
        assertEquals(200, service.assignRolePermissions(dto(2, 11L, 30L)).getCode());
        assertEquals("11,30", permissionIds(2));
        assertEquals("11", permissionIds(1));
        assertEquals("20", permissionIds(3));
        assertEquals("777", value("SELECT id FROM sys_role_permission WHERE role_id=3"));
        assertEquals(List.of(11L, 30L), service.listRolePermissionIds(2L).getData());
    }

    @Test
    void repeatedSaveDoesNotDuplicateRelations() throws Exception {
        service.assignRolePermissions(dto(2, 11L, 30L));
        service.assignRolePermissions(dto(2, 11L, 30L));
        assertEquals("11,30", permissionIds(2));
        assertEquals("2", value("SELECT COUNT(*) FROM sys_role_permission WHERE role_id=2"));
    }

    @Test
    void emptyListClearsOrdinaryRoleAndRepeatedClearSucceeds() throws Exception {
        service.assignRolePermissions(dto(2));
        service.assignRolePermissions(dto(2));
        assertEquals("", permissionIds(2));
        assertEquals(List.of(), service.listRolePermissionIds(2L).getData());
        assertEquals("11", permissionIds(1));
    }

    @Test
    void roleWithoutOldBindingsCanReceivePermissions() throws Exception {
        service.assignRolePermissions(dto(60, 11L));
        assertEquals("11", permissionIds(60));
    }

    @Test
    void adminCannotBeModifiedEvenWhenRequestKeepsExistingPermissions() throws Exception {
        for (RolePermissionAssignDTO request : List.of(dto(1), dto(1, 11L), dto(1, 11L, 30L))) {
            assertThrows(BusinessException.class, () -> service.assignRolePermissions(request));
        }
        assertEquals("11", permissionIds(1));
        assertEquals("201", value("SELECT id FROM sys_role_permission WHERE role_id=1"));
    }

    @Test
    void adminProtectionIgnoresCase() throws Exception {
        execute("UPDATE sys_role SET role_key='admin' WHERE id=1");
        assertThrows(BusinessException.class, () -> service.assignRolePermissions(dto(1, 30L)));
        assertEquals("11", permissionIds(1));
    }

    @Test
    void disabledOrdinaryRoleCanBeConfiguredWithoutBeingEnabled() throws Exception {
        service.assignRolePermissions(dto(45, 11L, 30L));
        assertEquals(List.of(11L, 30L), service.listRolePermissionIds(45L).getData());
        assertEquals("1", value("SELECT status FROM sys_role WHERE id=45"));
    }

    @Test
    void missingAndDeletedRolesAreRejected() throws Exception {
        assertThrows(BusinessException.class, () -> service.assignRolePermissions(dto(404, 11L)));
        assertThrows(BusinessException.class, () -> service.assignRolePermissions(dto(99, 11L)));
        assertEquals("11,20", permissionIds(2));
    }

    @Test
    void duplicateMissingAndDeletedPermissionsAreRejectedBeforeDeletion() throws Exception {
        for (RolePermissionAssignDTO request : List.of(dto(2, 11L, 11L), dto(2, 11L, 404L), dto(2, 11L, 99L))) {
            assertThrows(BusinessException.class, () -> service.assignRolePermissions(request));
            assertEquals("11,20", permissionIds(2));
            assertEquals("101,102", value("SELECT GROUP_CONCAT(id ORDER BY id) FROM sys_role_permission WHERE role_id=2"));
        }
    }

    @Test
    void invalidParametersAreRejectedWithoutDeletingOldRelations() throws Exception {
        List<RolePermissionAssignDTO> requests = new ArrayList<>();
        requests.add(null);
        requests.add(new RolePermissionAssignDTO());
        requests.add(dto(0, 11L));
        requests.add(dto(-1, 11L));
        requests.add(dto(2, (Long) null));
        requests.add(dto(2, 0L));
        requests.add(dto(2, -1L));
        RolePermissionAssignDTO missingPermissions = new RolePermissionAssignDTO();
        missingPermissions.setRoleId(2L);
        requests.add(missingPermissions);
        RolePermissionAssignDTO tooMany = dto(2);
        tooMany.setPermissionIds(Collections.nCopies(501, 11L));
        requests.add(tooMany);
        for (RolePermissionAssignDTO request : requests) {
            assertThrows(BusinessException.class, () -> service.assignRolePermissions(request));
        }
        assertEquals("11,20", permissionIds(2));
    }

    @Test
    void anonymousCannotSaveAndQueriesReturnFailure() throws Exception {
        operatorId = null;
        assertThrows(BusinessException.class, () -> service.assignRolePermissions(dto(2, 11L)));
        assertNotEquals(200, service.listPermissions().getCode());
        assertNotEquals(200, service.listRolePermissionIds(2L).getCode());
        assertEquals("11,20", permissionIds(2));
    }

    @Test
    void permissionOptionsExcludeDeletedPermissionsAndAreSorted() {
        List<Permission> permissions = service.listPermissions().getData();
        assertEquals(List.of(11L, 20L, 30L), permissions.stream().map(Permission::getId).toList());
    }

    @Test
    void existingPermissionQueryIsScopedAndDoesNotChangeAnyRows() throws Exception {
        String before = value("SELECT GROUP_CONCAT(CONCAT(id,':',role_id,':',permission_id) ORDER BY id) FROM sys_role_permission");
        assertEquals(List.of(11L, 20L), service.listRolePermissionIds(2L).getData());
        assertEquals(List.of(20L), service.listRolePermissionIds(3L).getData());
        assertEquals(List.of(), service.listRolePermissionIds(60L).getData());
        assertEquals(before, value("SELECT GROUP_CONCAT(CONCAT(id,':',role_id,':',permission_id) ORDER BY id) FROM sys_role_permission"));
    }

    @Test
    void roleQueryRejectsInvalidMissingAndDeletedRoleIds() {
        for (Long roleId : new Long[]{null, 0L, -1L, 404L, 99L}) {
            assertNotEquals(200, service.listRolePermissionIds(roleId).getCode());
        }
    }

    @Test
    void secondInsertDatabaseFailureRestoresOldBindingsAndOriginalIds() throws Exception {
        RolePermissionMapper failingMapper = (RolePermissionMapper) Proxy.newProxyInstance(
                RolePermissionMapper.class.getClassLoader(), new Class<?>[]{RolePermissionMapper.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("insert") && args[0] instanceof RolePermission relation
                            && Long.valueOf(30).equals(relation.getPermissionId())) {
                        relation.setId(777L);
                    }
                    try {
                        return method.invoke(mapper, args);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
        ReflectionTestUtils.setField(target, "rolePermissionMapper", failingMapper);
        assertThrows(DuplicateKeyException.class, () -> service.assignRolePermissions(dto(2, 11L, 30L)));
        assertEquals("11,20", permissionIds(2));
        assertEquals("101,102", value("SELECT GROUP_CONCAT(id ORDER BY id) FROM sys_role_permission WHERE role_id=2"));
        assertEquals("20", permissionIds(3));
        assertEquals("4", value("SELECT COUNT(*) FROM sys_role_permission"));
    }

    private RolePermissionAssignDTO dto(long roleId, Long... permissionIds) {
        RolePermissionAssignDTO request = new RolePermissionAssignDTO();
        request.setRoleId(roleId);
        request.setPermissionIds(Arrays.asList(permissionIds));
        return request;
    }

    private void cloneTemporary(String table) throws Exception {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SHOW CREATE TABLE blog." + table)) {
            assertTrue(result.next());
            execute(result.getString(2).replaceFirst("CREATE TABLE", "CREATE TEMPORARY TABLE"));
        }
    }

    private String permissionIds(long roleId) throws Exception {
        return value("SELECT COALESCE(GROUP_CONCAT(permission_id ORDER BY permission_id),'') FROM sys_role_permission WHERE role_id=" + roleId);
    }

    private String value(String sql) throws Exception {
        try (Statement statement = connection.createStatement(); ResultSet result = statement.executeQuery(sql)) {
            assertTrue(result.next());
            return result.getString(1);
        }
    }

    private void execute(String sql) throws Exception {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }
}
