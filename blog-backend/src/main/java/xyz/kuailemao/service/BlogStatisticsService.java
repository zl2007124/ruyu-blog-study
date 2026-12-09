package xyz.kuailemao.service;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import xyz.kuailemao.mapper.ArticleMapper;
import xyz.kuailemao.mapper.CommentMapper;

@Service
@Slf4j
public class BlogStatisticsService {

    @Resource
    private ArticleMapper articleMapper;

    @Resource
    private CommentMapper commentMapper;

    public void printStatistics() {

        Long articleCount = articleMapper.selectCount(null);
        Long commentCount = commentMapper.selectCount(null);

        log.info("博客统计：文章数量={}，评论数量={}",
                articleCount, commentCount);
    }
}