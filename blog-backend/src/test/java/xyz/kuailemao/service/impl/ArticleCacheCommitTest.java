package xyz.kuailemao.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import xyz.kuailemao.domain.DTO.ArticleUpdateDTO;
import xyz.kuailemao.domain.entity.Article;
import xyz.kuailemao.domain.entity.Tag;
import xyz.kuailemao.exceptions.BusinessException;
import xyz.kuailemao.mapper.ArticleMapper;
import xyz.kuailemao.mapper.ArticleTagMapper;
import xyz.kuailemao.mapper.TagMapper;
import xyz.kuailemao.service.ArticleService;
import xyz.kuailemao.utils.RedisCache;
import xyz.kuailemao.utils.SecurityUtils;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** 使用Spring事务代理验证提交回调时机，不连接真实MySQL或Redis。 */
class ArticleCacheCommitTest {
    private final RecordingTransactionManager transactions = new RecordingTransactionManager();
    private final ArticleMapper articles = stub(ArticleMapper.class);
    private final ArticleTagMapper relations = stub(ArticleTagMapper.class);
    private final TagMapper tags = stub(TagMapper.class);
    private final RedisCache cache = stub(RedisCache.class);
    private final SecurityUtils security = stub(SecurityUtils.class);
    private ArticleService service;
    private ArticleUpdateDTO dto;
    private boolean tagSaved;

    private static <T> T stub(Class<T> type) {
        return mock(type, withSettings().mockMaker("mock-maker-subclass"));
    }

    @BeforeEach
    void setup() {
        ArticleServiceImpl target = new ArticleServiceImpl();
        ReflectionTestUtils.setField(target, "articleMapper", articles);
        ReflectionTestUtils.setField(target, "articleTagMapper", relations);
        ReflectionTestUtils.setField(target, "tagMapper", tags);
        ReflectionTestUtils.setField(target, "redisCache", cache);
        ReflectionTestUtils.setField(target, "securityUtils", security);

        ProxyFactory proxy = new ProxyFactory(target);
        proxy.setInterfaces(ArticleService.class);
        proxy.addAdvice(new TransactionInterceptor(
                transactions, new AnnotationTransactionAttributeSource()));
        service = (ArticleService) proxy.getProxy();

        Article article = new Article();
        article.setId(56L);
        article.setUserId(123L);
        when(security.getCurrentUserId()).thenReturn(123L);
        when(articles.selectById(56L)).thenReturn(article);
        when(articles.update(isNull(), any(UpdateWrapper.class))).thenReturn(1);
        when(tags.selectById(3L)).thenReturn(new Tag());
        when(relations.insert(any())).thenAnswer(invocation -> {
            tagSaved = true;
            return 1;
        });

        dto = new ArticleUpdateDTO();
        dto.setId(56L);
        dto.setArticleTitle("Updated title");
        dto.setArticleContent("Updated content");
        dto.setStatus(1);
        dto.setTagIds(Collections.singletonList(3L));
    }

    @Test
    void cacheIsDeletedOnlyAfterTagsAndTransactionCommit() {
        doAnswer(invocation -> {
            assertTrue(tagSaved, "标签写入必须先完成");
            assertEquals(1, transactions.commits, "删除缓存前必须已提交");
            return null;
        }).when(cache).delete("blog:article:detail:56");

        assertEquals(200, service.updateArticle(dto).getCode());
        assertEquals(1, transactions.commits);
        assertEquals(0, transactions.rollbacks);
        verify(cache).delete("blog:article:detail:56");
    }

    @Test
    void tagWriteFailureRollsBackAndDoesNotDeleteCache() {
        when(relations.insert(any())).thenReturn(0);

        assertThrows(BusinessException.class, () -> service.updateArticle(dto));
        assertEquals(0, transactions.commits);
        assertEquals(1, transactions.rollbacks);
        verifyNoInteractions(cache);
    }

    @Test
    void cacheFailureDoesNotTurnCommittedSaveIntoFailure() {
        doThrow(new DataAccessResourceFailureException("simulated Redis outage"))
                .when(cache).delete("blog:article:detail:56");

        assertEquals(200, service.updateArticle(dto).getCode());
        assertEquals(1, transactions.commits);
        assertEquals(0, transactions.rollbacks);
        verify(cache).delete("blog:article:detail:56");
    }

    @Test
    void explicitRollbackDoesNotRunRegisteredCacheDeletion() {
        org.springframework.transaction.support.TransactionTemplate template =
                new org.springframework.transaction.support.TransactionTemplate(transactions);
        ArticleServiceImpl target = new ArticleServiceImpl();
        ReflectionTestUtils.setField(target, "redisCache", cache);

        template.execute(status -> {
            ReflectionTestUtils.invokeMethod(target, "evictArticleCacheAfterCommit", 56L);
            verifyNoInteractions(cache);
            status.setRollbackOnly();
            return null;
        });

        assertEquals(0, transactions.commits);
        assertEquals(1, transactions.rollbacks);
        verifyNoInteractions(cache);
    }

    private static class RecordingTransactionManager extends AbstractPlatformTransactionManager {
        int commits;
        int rollbacks;
        @Override protected Object doGetTransaction() { return new Object(); }
        @Override protected void doBegin(Object transaction, TransactionDefinition definition) { }
        @Override protected void doCommit(DefaultTransactionStatus status) { commits++; }
        @Override protected void doRollback(DefaultTransactionStatus status) { rollbacks++; }
    }
}
