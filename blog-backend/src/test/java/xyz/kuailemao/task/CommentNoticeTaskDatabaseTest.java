package xyz.kuailemao.task;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import org.apache.ibatis.logging.nologging.NoLoggingImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.transaction.support.TransactionTemplate;
import xyz.kuailemao.config.RabbitConfig;
import xyz.kuailemao.domain.DTO.CommentAuditDTO;
import xyz.kuailemao.domain.entity.Article;
import xyz.kuailemao.domain.entity.Comment;
import xyz.kuailemao.domain.entity.CommentNotice;
import xyz.kuailemao.domain.entity.User;
import xyz.kuailemao.listener.CommentNoticeListener;
import xyz.kuailemao.mapper.ArticleMapper;
import xyz.kuailemao.mapper.CommentMapper;
import xyz.kuailemao.mapper.CommentNoticeMapper;
import xyz.kuailemao.mapper.UserMapper;
import xyz.kuailemao.service.MailService;
import xyz.kuailemao.service.impl.CommentServiceImpl;
import xyz.kuailemao.utils.SecurityUtils;

import java.sql.Connection;
import java.sql.DriverManager;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.util.ReflectionTestUtils.setField;

/** 仅在本机连接的同名临时表上执行 SQL。消息队列和邮件服务均使用模拟对象。 */
@EnabledIfEnvironmentVariable(named = "RUYU_NOTICE_TEST_URL", matches = ".+")
class CommentNoticeTaskDatabaseTest {
    private Connection connection;
    private JdbcTemplate db;
    private CommentNoticeMapper notices;
    private final CommentNoticeTask task = new CommentNoticeTask();
    private final CommentNoticeListener listener = new CommentNoticeListener();
    private final RabbitTemplate rabbit = mock(RabbitTemplate.class);
    private final MailService mail = mock(MailService.class);
    private final CommentMapper comments = mock(CommentMapper.class, withSettings().mockMaker("mock-maker-proxy"));
    private final ArticleMapper articles = mock(ArticleMapper.class, withSettings().mockMaker("mock-maker-proxy"));

    @BeforeEach
    void setup() throws Exception {
        String url = System.getenv("RUYU_NOTICE_TEST_URL");
        assertTrue(url.startsWith("jdbc:mysql://localhost:") || url.startsWith("jdbc:mysql://127.0.0.1:"));
        connection = DriverManager.getConnection(url, System.getenv("RUYU_NOTICE_TEST_USER"),
                System.getenv("RUYU_NOTICE_TEST_PASSWORD"));
        assertEquals("blog", connection.getCatalog());
        var source = new SingleConnectionDataSource(connection, true);
        db = new JdbcTemplate(source);
        String ddl = db.queryForObject("SHOW CREATE TABLE t_comment_notice", (rs, row) -> rs.getString(2));
        assertTrue(ddl.startsWith("CREATE TABLE `t_comment_notice`"));
        db.execute(ddl.replaceFirst("CREATE TABLE ", "CREATE TEMPORARY TABLE "));

        var configuration = new MybatisConfiguration();
        configuration.setMapUnderscoreToCamelCase(true);
        configuration.setLogImpl(NoLoggingImpl.class);
        var factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(source);
        factory.setConfiguration(configuration);
        var sessions = factory.getObject();
        sessions.getConfiguration().addMapper(CommentNoticeMapper.class);
        notices = new SqlSessionTemplate(sessions).getMapper(CommentNoticeMapper.class);
        setField(task, "commentNoticeMapper", notices);
        setField(task, "rabbitTemplate", rabbit);
        setField(listener, "commentNoticeMapper", notices);
        setField(listener, "commentMapper", comments);
        setField(listener, "mailService", mail);
    }

    @AfterEach
    void close() throws Exception {
        if (connection != null) connection.close();
    }

    private void insert(long id, int status, int retries) {
        db.update("INSERT INTO t_comment_notice (id,comment_id,status,retry_count,next_retry_time) "
                + "VALUES (?,100,?,?,NOW() - INTERVAL 1 MINUTE)", id, status, retries);
    }

    private void expire(long id) {
        db.update("UPDATE t_comment_notice SET next_retry_time=NOW() - INTERVAL 1 MINUTE WHERE id=?", id);
    }

    private void allowMail() {
        var users = mock(UserMapper.class, withSettings().mockMaker("mock-maker-proxy"));
        setField(listener, "articleMapper", articles);
        setField(listener, "userMapper", users);
        when(comments.selectById(100L)).thenReturn(Comment.builder().type(1).typeId(25L).isCheck(1)
                .commentUserId(2L).commentContent("text").build());
        Article article = new Article();
        article.setUserId(3L);
        article.setStatus(1);
        article.setArticleTitle("title");
        when(articles.selectById(25L)).thenReturn(article);
        User author = new User();
        author.setIsDisable(0);
        author.setIsDeleted(0);
        author.setEmail("author@example.org");
        when(users.selectById(3L)).thenReturn(author);
    }

    @Test
    void failedFirstPublishIsCompensatedWithTheSameGeneratedIdAfterCommit() {
        var service = new CommentServiceImpl();
        var security = mock(SecurityUtils.class);
        when(security.getCurrentUserId()).thenReturn(5L);
        Article article = new Article();
        article.setStatus(1);
        when(articles.selectById(25L)).thenReturn(article);
        when(comments.selectById(100L)).thenReturn(Comment.builder().id(100L).type(1).typeId(25L).isCheck(0).build());
        when(comments.update(isNull(), any())).thenReturn(1);
        setField(service, "securityUtils", security);
        setField(service, "articleMapper", articles);
        setField(service, "commentMapper", comments);
        setField(service, "commentNoticeMapper", notices);
        setField(service, "rabbitTemplate", rabbit);
        var dto = new CommentAuditDTO();
        dto.setId(100L);
        dto.setIsCheck(1);
        doThrow(new AmqpException("offline")).doNothing().when(rabbit)
                .convertAndSend(eq(RabbitConfig.COMMENT_QUEUE), anyString());
        var tx = new TransactionTemplate(new DataSourceTransactionManager(db.getDataSource()));
        Long noticeId = tx.execute(status -> {
            service.auditComment(dto);
            verifyNoInteractions(rabbit);
            return db.queryForObject("SELECT id FROM t_comment_notice WHERE comment_id=100", Long.class);
        });
        assertNotNull(noticeId);
        String message = noticeId.toString();
        verify(rabbit).convertAndSend(RabbitConfig.COMMENT_QUEUE, message);
        task.retryCommentNotice();
        verifyNoMoreInteractions(rabbit);
        expire(noticeId);
        task.retryCommentNotice();
        verify(rabbit, times(2)).convertAndSend(RabbitConfig.COMMENT_QUEUE, message);
        assertEquals(1, notices.selectById(noticeId).getRetryCount());
    }

    @Test
    void onlyDuePendingTimedOutAndFailedTasksAreRepublished() {
        for (int status = 0; status <= 4; status++) insert(10 + status, status, 0);
        insert(20, 3, 3);
        insert(21, 0, 0);
        db.update("UPDATE t_comment_notice SET next_retry_time=NOW() + INTERVAL 1 HOUR WHERE id=21");
        task.retryCommentNotice();
        task.retryCommentNotice();
        for (long id : new long[]{10, 11, 13}) {
            verify(rabbit).convertAndSend(RabbitConfig.COMMENT_QUEUE, String.valueOf(id));
            CommentNotice taskRow = notices.selectById(id);
            assertEquals(0, taskRow.getStatus());
            assertEquals(1, taskRow.getRetryCount());
            assertTrue(taskRow.getNextRetryTime().getTime() > System.currentTimeMillis() + 100_000);
        }
        verifyNoMoreInteractions(rabbit);
    }

    @Test
    void brokerFailureDoesNotStopOtherTasksOrExceedRetryLimit() {
        insert(1, 0, 0);
        insert(2, 3, 0);
        doThrow(new AmqpException("offline")).when(rabbit).convertAndSend(RabbitConfig.COMMENT_QUEUE, "1");
        for (int i = 0; i < 4; i++) {
            expire(1);
            task.retryCommentNotice();
        }
        verify(rabbit, times(3)).convertAndSend(RabbitConfig.COMMENT_QUEUE, "1");
        verify(rabbit).convertAndSend(RabbitConfig.COMMENT_QUEUE, "2");
        assertEquals(3, notices.selectById(1L).getRetryCount());
    }

    @Test
    void failedMailIsRetriedOnceAndDuplicateDeliveryDoesNotResend() {
        insert(1, 0, 0);
        allowMail();
        doThrow(new IllegalStateException("offline")).doNothing().when(mail)
                .sendCommentNotice(anyString(), anyString(), anyString());
        listener.receive("1");
        assertEquals(3, notices.selectById(1L).getStatus());
        task.retryCommentNotice();
        verifyNoInteractions(rabbit);
        expire(1);
        task.retryCommentNotice();
        verify(rabbit).convertAndSend(RabbitConfig.COMMENT_QUEUE, "1");
        listener.receive("1");
        listener.receive("1");
        verify(mail, times(2)).sendCommentNotice("author@example.org", "title", "text");
        assertEquals(2, notices.selectById(1L).getStatus());
        assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM t_comment_notice", Integer.class));
    }

    @Test
    void lateConsumerCannotCompleteANewerAttempt() {
        insert(1, 0, 0);
        allowMail();
        doAnswer(call -> {
            CommentNotice processing = notices.selectById(1L);
            assertEquals(1, processing.getStatus());
            assertTrue(processing.getNextRetryTime().getTime() > System.currentTimeMillis() + 580_000);
            expire(1);
            task.retryCommentNotice();
            // 模拟下一轮消费者已经领取任务，旧消费者此时才返回。
            db.update("UPDATE t_comment_notice SET status=1 WHERE id=1 AND status=0 AND retry_count=1");
            return null;
        }).when(mail).sendCommentNotice(anyString(), anyString(), anyString());
        listener.receive("1");
        assertEquals(1, notices.selectById(1L).getStatus());
        assertEquals(1, notices.selectById(1L).getRetryCount());
    }

    @Test
    void eachScanIsLimitedToOneHundredAndRechecksForConcurrentCompletion() {
        for (long id = 1; id <= 101; id++) insert(id, 1, 0);
        doAnswer(call -> {
            db.update("UPDATE t_comment_notice SET status=2 WHERE id=2");
            return null;
        }).when(rabbit).convertAndSend(RabbitConfig.COMMENT_QUEUE, "1");
        task.retryCommentNotice();
        verify(rabbit, times(99)).convertAndSend(eq(RabbitConfig.COMMENT_QUEUE), anyString());
        assertEquals(2, notices.selectById(2L).getStatus());
        assertEquals(0, notices.selectById(101L).getRetryCount());
        task.retryCommentNotice();
        verify(rabbit).convertAndSend(RabbitConfig.COMMENT_QUEUE, "101");
    }
}
