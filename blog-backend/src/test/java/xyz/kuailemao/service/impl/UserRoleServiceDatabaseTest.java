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
import xyz.kuailemao.domain.DTO.UserRoleAssignDTO;
import xyz.kuailemao.domain.entity.UserRole;
import xyz.kuailemao.exceptions.BusinessException;
import xyz.kuailemao.mapper.RoleMapper;
import xyz.kuailemao.mapper.UserMapper;
import xyz.kuailemao.mapper.UserRoleMapper;
import xyz.kuailemao.service.UserRoleService;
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
 * 真实MyBatis/MySQL及Spring事务，只写当前连接的同名临时表。
 * 不启动应用，不访问Redis/MQ/SMTP，不修改真实用户或授权记录。
 */
@EnabledIfEnvironmentVariable(named = "RUYU_ROLE_TEST_URL", matches = ".+")
class UserRoleServiceDatabaseTest {
    private Connection connection;
    private UserRoleService service;
    private UserRoleServiceImpl target;
    private UserRoleMapper mapper;
    private Long operatorId = 20L;

    @BeforeEach
    void setup() throws Exception {
        String url = System.getenv("RUYU_ROLE_TEST_URL");
        assertTrue(url.startsWith("jdbc:mysql://localhost:")
                || url.startsWith("jdbc:mysql://127.0.0.1:"));
        connection = DriverManager.getConnection(url,
                System.getenv("RUYU_ROLE_TEST_USER"),
                System.getenv("RUYU_ROLE_TEST_PASSWORD"));
        assertEquals("blog", connection.getCatalog());
        connection.setAutoCommit(true);

        cloneTemporary("sys_role");
        cloneTemporary("sys_user_role");
        execute("CREATE TEMPORARY TABLE sys_user (id BIGINT UNSIGNED PRIMARY KEY, "
                + "is_disable INT, is_deleted INT)");
        execute("INSERT INTO sys_user VALUES "
                + "(10,0,0),(20,0,0),(30,0,0),(40,1,0),(50,0,1),(60,0,0)");
        execute("INSERT INTO sys_role(id,role_name,role_key,status,order_num,create_time,update_time,is_deleted) VALUES "
                + "(1,'admin','ADMIN',0,0,NOW(),NOW(),0),"
                + "(2,'test','TEST',0,1,NOW(),NOW(),0),"
                + "(3,'user','USER',0,2,NOW(),NOW(),0),"
                + "(45,'disabled','DISABLED',1,3,NOW(),NOW(),0),"
                + "(99,'deleted','DELETED',0,4,NOW(),NOW(),1)");
        execute("INSERT INTO sys_user_role(id,user_id,role_id) VALUES "
                + "(101,10,3),(102,10,2),(201,20,1),(777,30,2)");

        SingleConnectionDataSource dataSource = new SingleConnectionDataSource(connection, true);
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.setMapUnderscoreToCamelCase(true);
        configuration.setLogImpl(NoLoggingImpl.class);
        MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        factory.setConfiguration(configuration);
        var sessionFactory = factory.getObject();
        assertNotNull(sessionFactory);
        sessionFactory.getConfiguration().addMapper(UserMapper.class);
        sessionFactory.getConfiguration().addMapper(RoleMapper.class);
        sessionFactory.getConfiguration().addMapper(UserRoleMapper.class);
        SqlSessionTemplate template = new SqlSessionTemplate(sessionFactory);
        mapper = template.getMapper(UserRoleMapper.class);

        target = new UserRoleServiceImpl();
        ReflectionTestUtils.setField(target, "userMapper", template.getMapper(UserMapper.class));
        ReflectionTestUtils.setField(target, "roleMapper", template.getMapper(RoleMapper.class));
        ReflectionTestUtils.setField(target, "userRoleMapper", mapper);
        ReflectionTestUtils.setField(target, "securityUtils", new SecurityUtils() {
            @Override
            public Long getCurrentUserId() {
                return operatorId;
            }
        });
        ProxyFactory proxy = new ProxyFactory(target);
        proxy.setInterfaces(UserRoleService.class);
        proxy.addAdvice(new TransactionInterceptor(new DataSourceTransactionManager(dataSource),
                new AnnotationTransactionAttributeSource()));
        service = (UserRoleService) proxy.getProxy();
    }

    @AfterEach
    void cleanup() throws Exception {
        if (connection != null) {
            connection.close();
        }
    }

    @Test
    void roleQueryReturnsOnlyTargetUsersBindingsWithoutChangingAnyRows() throws Exception {
        String before = value("SELECT GROUP_CONCAT(CONCAT(id,':',user_id,':',role_id) ORDER BY id) FROM sys_user_role");
        assertEquals(List.of(2L, 3L), service.listUserRoleIds(10L).getData());
        assertEquals(List.of(1L), service.listUserRoleIds(20L).getData());
        assertEquals(before, value("SELECT GROUP_CONCAT(CONCAT(id,':',user_id,':',role_id) ORDER BY id) FROM sys_user_role"));
    }

    @Test
    void roleQueryReturnsSuccessfulEmptyListForUserWithoutBindings() {
        var result = service.listUserRoleIds(60L);
        assertEquals(200, result.getCode());
        assertEquals(List.of(), result.getData());
    }

    @Test
    void roleQueryKeepsDisabledRoleBindings() throws Exception {
        execute("INSERT INTO sys_user_role(user_id,role_id) VALUES (10,45)");
        assertEquals(List.of(2L, 3L, 45L), service.listUserRoleIds(10L).getData());
    }

    @Test
    void administratorCanInspectDisabledUsersBindings() throws Exception {
        execute("INSERT INTO sys_user_role(user_id,role_id) VALUES (40,3)");
        assertEquals(List.of(3L), service.listUserRoleIds(40L).getData());
    }

    @Test
    void roleQueryRejectsAnonymousInvalidAndMissingOrDeletedUsers() {
        for (Long userId : new Long[]{null, 0L, -1L, 404L, 50L}) {
            assertThrows(BusinessException.class, () -> service.listUserRoleIds(userId));
        }
        operatorId = null;
        assertThrows(BusinessException.class, () -> service.listUserRoleIds(10L));
    }

    @Test
    void replacementStoresExactlyRequestedRolesAndLeavesOtherUsersUntouched() throws Exception {
        assertEquals(200, service.assignUserRoles(dto(10, 3L, 45L)).getCode());
        assertEquals("3,45", roleIds(10));
        assertEquals("1", roleIds(20));
        assertEquals("2", roleIds(30));
        assertEquals("777", value("SELECT id FROM sys_user_role WHERE user_id=30"));
    }

    @Test
    void emptyListClearsRolesAndRepeatedClearSucceeds() throws Exception {
        service.assignUserRoles(dto(10));
        service.assignUserRoles(dto(10));
        assertEquals("", roleIds(10));
        assertEquals("1", roleIds(20));
    }

    @Test
    void userWithoutAnyOldRelationsCanReceiveRoles() throws Exception {
        service.assignUserRoles(dto(60, 3L));
        assertEquals("3", roleIds(60));
    }

    @Test
    void duplicateMissingAndDeletedRolesAreRejectedBeforeDeletion() throws Exception {
        for (UserRoleAssignDTO request : List.of(dto(10, 3L, 3L), dto(10, 3L, 404L), dto(10, 3L, 99L))) {
            assertThrows(BusinessException.class, () -> service.assignUserRoles(request));
            assertEquals("2,3", roleIds(10));
            assertEquals("101,102", value("SELECT GROUP_CONCAT(id ORDER BY id) FROM sys_user_role WHERE user_id=10"));
        }
    }

    @Test
    void existingAdminCannotBeRemovedOrCleared() throws Exception {
        assertThrows(BusinessException.class, () -> service.assignUserRoles(dto(20, 3L)));
        assertThrows(BusinessException.class, () -> service.assignUserRoles(dto(20)));
        assertEquals("1", roleIds(20));
    }

    @Test
    void adminCanBeRetainedWhileOtherRolesChange() throws Exception {
        service.assignUserRoles(dto(20, 1L, 3L));
        assertEquals("1,3", roleIds(20));
    }

    @Test
    void disabledAdminBindingIsStillProtected() throws Exception {
        execute("UPDATE sys_role SET status=1 WHERE id=1");
        assertThrows(BusinessException.class, () -> service.assignUserRoles(dto(20)));
        assertEquals("1", roleIds(20));
    }

    @Test
    void missingDisabledAndDeletedUsersAreRejected() throws Exception {
        for (long userId : new long[]{404, 40, 50}) {
            assertThrows(BusinessException.class, () -> service.assignUserRoles(dto(userId, 3L)));
        }
        assertEquals("2,3", roleIds(10));
    }

    @Test
    void anonymousUserIsRejected() throws Exception {
        operatorId = null;
        assertThrows(BusinessException.class, () -> service.assignUserRoles(dto(10, 3L)));
        assertEquals("2,3", roleIds(10));
    }

    @Test
    void invalidParametersAreRejectedWithoutChangingRelations() throws Exception {
        List<UserRoleAssignDTO> requests = new ArrayList<>();
        requests.add(null);
        requests.add(new UserRoleAssignDTO());
        requests.add(dto(0, 3L));
        requests.add(dto(-1, 3L));
        requests.add(dto(10, (Long) null));
        requests.add(dto(10, 0L));
        requests.add(dto(10, -1L));
        UserRoleAssignDTO missingRoles = new UserRoleAssignDTO();
        missingRoles.setUserId(10L);
        requests.add(missingRoles);
        UserRoleAssignDTO tooManyRoles = dto(10);
        tooManyRoles.setRoleIds(Collections.nCopies(101, 3L));
        requests.add(tooManyRoles);
        for (UserRoleAssignDTO request : requests) {
            assertThrows(BusinessException.class, () -> service.assignUserRoles(request));
        }
        assertEquals("2,3", roleIds(10));
    }

    @Test
    void secondInsertDatabaseFailureRollsBackDeletionAndFirstInsert() throws Exception {
        // 只给第二次插入指定一个已占用主键，让真实MySQL唯一约束报错。
        UserRoleMapper failingMapper = (UserRoleMapper) Proxy.newProxyInstance(
                UserRoleMapper.class.getClassLoader(), new Class<?>[]{UserRoleMapper.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("insert") && args[0] instanceof UserRole relation
                            && Long.valueOf(45).equals(relation.getRoleId())) {
                        relation.setId(777L);
                    }
                    try {
                        return method.invoke(mapper, args);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
        ReflectionTestUtils.setField(target, "userRoleMapper", failingMapper);

        assertThrows(DuplicateKeyException.class, () -> service.assignUserRoles(dto(10, 3L, 45L)));
        assertEquals("2,3", roleIds(10));
        assertEquals("101,102", value("SELECT GROUP_CONCAT(id ORDER BY id) FROM sys_user_role WHERE user_id=10"));
        assertEquals("2", roleIds(30));
        assertEquals("4", value("SELECT COUNT(*) FROM sys_user_role"));
    }

    private UserRoleAssignDTO dto(long userId, Long... roleIds) {
        UserRoleAssignDTO request = new UserRoleAssignDTO();
        request.setUserId(userId);
        request.setRoleIds(Arrays.asList(roleIds));
        return request;
    }

    private void cloneTemporary(String table) throws Exception {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SHOW CREATE TABLE blog." + table)) {
            assertTrue(result.next());
            execute(result.getString(2).replaceFirst("CREATE TABLE", "CREATE TEMPORARY TABLE"));
        }
    }

    private String roleIds(long userId) throws Exception {
        return value("SELECT COALESCE(GROUP_CONCAT(role_id ORDER BY role_id),'') FROM sys_user_role WHERE user_id=" + userId);
    }

    private String value(String query) throws Exception {
        try (Statement statement = connection.createStatement(); ResultSet result = statement.executeQuery(query)) {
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
