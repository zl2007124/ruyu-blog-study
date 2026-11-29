package xyz.kuailemao.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.stereotype.Service;
import xyz.kuailemao.domain.entity.Article;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.service.ArticleService;

/**
 * 文章服务实现（Day 3 + Day 11 实现）。
 *
 * 缓存思路（Day 11）：
 * - 列表：分页查 DB
 * - 详情：先查 Redis，命中直接返回；未命中查 DB 再写回 Redis
 * - 修改/删除：先更新 DB，再删除对应缓存 key（保证一致性）
 * - 防穿透：查不到的空数据也缓存 null/标记（或短过期时间）
 */
@Service
public class ArticleServiceImpl implements ArticleService {

    @Override
    public ResponseResult<?> listArticle(Integer page, Integer pageSize, Long categoryId, String keyword) {
        // TODO: Day 3 实现 —— 用 MyBatis-Plus 的 Page + LambdaQueryWrapper 组合查询
        throw new UnsupportedOperationException("TODO: Day 3 实现 listArticle");
    }

    @Override
    public ResponseResult<Article> getArticleDetail(Long id) {
        // TODO: Day 11 实现 —— 先查缓存，未命中查 DB 并回写缓存
        throw new UnsupportedOperationException("TODO: Day 11 实现 getArticleDetail");
    }

    @Override
    public ResponseResult<Void> addArticle(Article article) {
        // TODO: Day 3 实现
        throw new UnsupportedOperationException("TODO: Day 3 实现 addArticle");
    }

    @Override
    public ResponseResult<Void> updateArticle(Article article) {
        // TODO: Day 11 实现 —— 更新后删除缓存
        throw new UnsupportedOperationException("TODO: Day 11 实现 updateArticle");
    }

    @Override
    public ResponseResult<Void> deleteArticle(Long id) {
        // TODO: Day 3 实现
        throw new UnsupportedOperationException("TODO: Day 3 实现 deleteArticle");
    }
}
