package xyz.kuailemao.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import org.apache.ibatis.logging.nologging.NoLoggingImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.test.util.ReflectionTestUtils;
import xyz.kuailemao.domain.entity.Favorite;
import xyz.kuailemao.exceptions.BusinessException;
import xyz.kuailemao.mapper.ArticleMapper;
import xyz.kuailemao.mapper.FavoriteMapper;
import xyz.kuailemao.utils.SecurityUtils;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 显式提供本机测试连接后运行。仅写当前连接的TEMPORARY表，关闭连接自动清理；
 * 使用真实MyBatis-Plus、MySQL及原收藏表索引，不启动应用/MQ/Redis/邮件。
 */
@EnabledIfEnvironmentVariable(named = "RUYU_FAVORITE_TEST_URL", matches = ".+")
class FavoriteServiceDatabaseTest {
    private Connection connection;
    private FavoriteServiceImpl service;
    private FavoriteMapper mapper;
    private Long currentUserId = 3L;

    @BeforeEach
    void setup() throws Exception {
        String url = System.getenv("RUYU_FAVORITE_TEST_URL");
        assertTrue(url.startsWith("jdbc:mysql://localhost:")
                || url.startsWith("jdbc:mysql://127.0.0.1:"));
        connection = DriverManager.getConnection(url,
                System.getenv("RUYU_FAVORITE_TEST_USER"),
                System.getenv("RUYU_FAVORITE_TEST_PASSWORD"));
        assertEquals("blog", connection.getCatalog());
        connection.setAutoCommit(true);

        // 同名临时表只对本连接可见，遮蔽原表；不复制任何原记录。
        String favoriteSchema;
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SHOW CREATE TABLE blog.t_favorite")) {
            assertTrue(result.next());
            favoriteSchema = result.getString(2);
        }
        execute(favoriteSchema.replaceFirst("CREATE TABLE", "CREATE TEMPORARY TABLE"));
        execute("CREATE TEMPORARY TABLE t_article (id BIGINT PRIMARY KEY, "
                + "status INT, is_deleted INT NOT NULL DEFAULT 0)");
        execute("INSERT INTO t_article VALUES (10,1,0),(20,2,0),(30,3,0),(40,1,1)");

        SingleConnectionDataSource dataSource = new SingleConnectionDataSource(connection, true);
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.setMapUnderscoreToCamelCase(true);
        configuration.setLogImpl(NoLoggingImpl.class);
        MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        factory.setConfiguration(configuration);
        var sessionFactory = factory.getObject();
        assertNotNull(sessionFactory);
        sessionFactory.getConfiguration().addMapper(FavoriteMapper.class);
        sessionFactory.getConfiguration().addMapper(ArticleMapper.class);
        SqlSessionTemplate template = new SqlSessionTemplate(sessionFactory);
        mapper = template.getMapper(FavoriteMapper.class);

        service = new FavoriteServiceImpl();
        ReflectionTestUtils.setField(service, "favoriteMapper", mapper);
        ReflectionTestUtils.setField(service, "articleMapper", template.getMapper(ArticleMapper.class));
        ReflectionTestUtils.setField(service, "securityUtils", new SecurityUtils() {
            @Override
            public Long getCurrentUserId() {
                return currentUserId;
            }
        });
    }

    @AfterEach
    void cleanup() throws Exception {
        if (connection != null) {
            connection.close();
        }
    }

    @Test
    void firstFavoriteStoresOneActiveRelation() throws Exception {
        assertEquals(200, service.favoriteArticle(10L).getCode());
        FavoriteRow row = row(3, 1);
        assertTrue(row.id() > 0);
        assertEquals(1, row.active());
        assertEquals(0, row.deleted());
        assertNotNull(row.time());
        assertEquals(1, count());
        assertTrue(service.isFavoriteArticle(10L).getData());
    }

    @Test
    void repeatedFavoriteKeepsIdAndTime() throws Exception {
        service.favoriteArticle(10L);
        execute("UPDATE t_favorite SET create_time='2020-01-01 00:00:00'");
        FavoriteRow before = row(3, 1);
        service.favoriteArticle(10L);
        assertEquals(before, row(3, 1));
        assertEquals(1, count());
    }

    @Test
    void cancellationAndRepeatedCancellationKeepTheRecordAndTime() throws Exception {
        service.favoriteArticle(10L);
        FavoriteRow before = row(3, 1);
        service.cancelFavoriteArticle(10L);
        service.cancelFavoriteArticle(10L);
        FavoriteRow after = row(3, 1);
        assertEquals(before.id(), after.id());
        assertEquals(before.time(), after.time());
        assertEquals(0, after.active());
        assertEquals(0, after.deleted());
        assertEquals(1, count());
        assertFalse(service.isFavoriteArticle(10L).getData());
    }

    @Test
    void recollectionRestoresSameRecordAndRefreshesTime() throws Exception {
        service.favoriteArticle(10L);
        service.cancelFavoriteArticle(10L);
        execute("UPDATE t_favorite SET create_time='2020-01-01 00:00:00'");
        FavoriteRow before = row(3, 1);
        service.favoriteArticle(10L);
        FavoriteRow after = row(3, 1);
        assertEquals(before.id(), after.id());
        assertEquals(1, after.active());
        assertTrue(after.time().after(before.time()));
        assertEquals(1, count());
    }

    @Test
    void historicalDeletedRelationIsNotEffectiveAndCanBeRestored() throws Exception {
        service.favoriteArticle(10L);
        long id = row(3, 1).id();
        execute("UPDATE t_favorite SET is_deleted=1");
        assertFalse(service.isFavoriteArticle(10L).getData());
        service.favoriteArticle(10L);
        assertEquals(id, row(3, 1).id());
        assertEquals(0, row(3, 1).deleted());
        assertTrue(service.isFavoriteArticle(10L).getData());
    }

    @Test
    void cancellationWithoutRelationSucceedsWithoutInsert() throws Exception {
        assertEquals(200, service.cancelFavoriteArticle(10L).getCode());
        assertFalse(service.isFavoriteArticle(10L).getData());
        assertEquals(0, count());
    }

    @Test
    void usersAndObjectTypesRemainIndependent() throws Exception {
        service.favoriteArticle(10L);
        currentUserId = 4L;
        assertFalse(service.isFavoriteArticle(10L).getData());
        service.favoriteArticle(10L);
        execute("INSERT INTO t_favorite(user_id,type,type_id,is_check,create_time,is_deleted) "
                + "VALUES(4,2,10,1,NOW(),0)");
        service.cancelFavoriteArticle(10L);
        assertEquals(1, row(3, 1).active());
        assertEquals(0, row(4, 1).active());
        assertEquals(1, row(4, 2).active());
        assertEquals(3, count());
    }

    @Test
    void anonymousCannotUseAnyPersonalOperation() throws Exception {
        currentUserId = null;
        assertThrows(BusinessException.class, () -> service.favoriteArticle(10L));
        assertThrows(BusinessException.class, () -> service.cancelFavoriteArticle(10L));
        assertThrows(BusinessException.class, () -> service.isFavoriteArticle(10L));
        assertEquals(0, count());
    }

    @Test
    void invalidIdsAreRejected() throws Exception {
        for (Long id : new Long[]{null, 0L, -1L}) {
            assertThrows(BusinessException.class, () -> service.favoriteArticle(id));
            assertThrows(BusinessException.class, () -> service.cancelFavoriteArticle(id));
            assertThrows(BusinessException.class, () -> service.isFavoriteArticle(id));
        }
        assertEquals(0, count());
    }

    @Test
    void unavailableArticlesCannotBeFavoritedOrQueried() throws Exception {
        for (Long id : new Long[]{20L, 30L, 40L, 999L}) {
            assertThrows(BusinessException.class, () -> service.favoriteArticle(id));
            assertThrows(BusinessException.class, () -> service.isFavoriteArticle(id));
        }
        assertEquals(0, count());
    }

    @Test
    void unavailableArticleStillAllowsOwnCancellation() throws Exception {
        service.favoriteArticle(10L);
        execute("UPDATE t_article SET status=2 WHERE id=10");
        assertEquals(200, service.cancelFavoriteArticle(10L).getCode());
        assertEquals(0, row(3, 1).active());
        execute("UPDATE t_article SET is_deleted=1 WHERE id=10");
        assertEquals(200, service.cancelFavoriteArticle(10L).getCode());
    }

    @Test
    void duplicateInsertRaceUsesDatabaseConstraintAndReturnsSuccess() throws Exception {
        injectInsertRace(false);
        assertEquals(200, service.favoriteArticle(10L).getCode());
        assertEquals(1, count());
        assertEquals(1, row(3, 1).active());
    }

    @Test
    void duplicateInsertRaceCanRestoreTheWinnerIfItWasCancelled() throws Exception {
        injectInsertRace(true);
        assertEquals(200, service.favoriteArticle(10L).getCode());
        assertEquals(1, count());
        assertEquals(1, row(3, 1).active());
    }

    @Test
    void unrelatedDuplicateKeyIsNotReportedAsSuccessfulFavorite() throws Exception {
        execute("INSERT INTO t_favorite(id,user_id,type,type_id,is_check,create_time,is_deleted) "
                + "VALUES(99,8,2,10,1,NOW(),0)");
        FavoriteMapper delegate = mapper;
        FavoriteMapper proxy = (FavoriteMapper) Proxy.newProxyInstance(
                FavoriteMapper.class.getClassLoader(), new Class<?>[]{FavoriteMapper.class},
                (object, method, args) -> {
                    if (method.getName().equals("insert")) {
                        ((Favorite) args[0]).setId(99L);
                    }
                    try {
                        return method.invoke(delegate, args);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
        ReflectionTestUtils.setField(service, "favoriteMapper", proxy);
        assertThrows(DuplicateKeyException.class, () -> service.favoriteArticle(10L));
        assertEquals(1, count());
        assertNull(row(3, 1));
    }

    private void injectInsertRace(boolean cancelWinner) {
        FavoriteMapper delegate = mapper;
        FavoriteMapper proxy = (FavoriteMapper) Proxy.newProxyInstance(
                FavoriteMapper.class.getClassLoader(), new Class<?>[]{FavoriteMapper.class},
                (object, method, args) -> {
                    if (method.getName().equals("insert")) {
                        // 模拟另一请求先提交。随后真实INSERT触发真实唯一键异常。
                        Favorite winner = new Favorite();
                        winner.setUserId(3L);
                        winner.setType(1);
                        winner.setTypeId(10L);
                        winner.setIsCheck(cancelWinner ? 0 : 1);
                        winner.setIsDeleted(0);
                        winner.setCreateTime(new java.util.Date());
                        delegate.insert(winner);
                    }
                    try {
                        return method.invoke(delegate, args);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
        ReflectionTestUtils.setField(service, "favoriteMapper", proxy);
    }

    private FavoriteRow row(long userId, int type) throws Exception {
        try (var statement = connection.prepareStatement(
                "SELECT id,is_check,is_deleted,create_time FROM t_favorite "
                        + "WHERE user_id=? AND type=? AND type_id=10")) {
            statement.setLong(1, userId);
            statement.setInt(2, type);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return null;
                }
                return new FavoriteRow(result.getLong(1), result.getInt(2),
                        result.getInt(3), result.getTimestamp(4));
            }
        }
    }

    private int count() throws Exception {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM t_favorite")) {
            assertTrue(result.next());
            return result.getInt(1);
        }
    }

    private void execute(String sql) throws Exception {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private record FavoriteRow(long id, int active, int deleted, Timestamp time) {}
}
