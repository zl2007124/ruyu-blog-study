package xyz.kuailemao.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import xyz.kuailemao.domain.entity.Article;
import xyz.kuailemao.mapper.ArticleMapper;
import xyz.kuailemao.utils.RedisCache;

import java.util.List;

@Service
@Slf4j
public class ArticleVisitService {

    @Resource
    private ArticleMapper articleMapper;

    @Resource
    private RedisCache redisCache;

    public void syncVisitCount() {

        // 只查询文章编号，不读取正文等大字段
        QueryWrapper<Article> condition = new QueryWrapper<>();
        condition.select("id");

        // MyBatis-Plus 会排除逻辑删除的文章
        List<Article> articles = articleMapper.selectList(condition);

        int updatedCount = 0;

        for (Article article : articles) {

            Long articleId = article.getId();

            String key = "blog:article:visit:" + articleId;
            Long visitCount = redisCache.get(key, Long.class);

            // Redis 没有计数，保留数据库原值
            if (visitCount == null) {
                continue;
            }

            int result =
                    articleMapper.updateVisitCount(articleId, visitCount);

            if (result > 0) {
                updatedCount++;
            }
        }

        log.info("文章浏览量同步完成，本次更新了{}篇文章", updatedCount);
    }
}