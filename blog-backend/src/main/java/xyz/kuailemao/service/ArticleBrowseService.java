package xyz.kuailemao.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import xyz.kuailemao.domain.entity.Article;
import xyz.kuailemao.domain.entity.Category;
import xyz.kuailemao.domain.vo.ArticleListVO;
import xyz.kuailemao.exceptions.BusinessException;
import xyz.kuailemao.mapper.ArticleMapper;
import xyz.kuailemao.mapper.CategoryMapper;
import xyz.kuailemao.utils.RedisCache;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

/** 重复性较高的前台查询。仅返回公开、未删除文章，浏览这些列表不会增加阅读量。 */
@Service
public class ArticleBrowseService {
    @Resource
    private ArticleMapper articleMapper;
    @Resource
    private CategoryMapper categoryMapper;
    @Resource
    private RedisCache redisCache;
    @Resource
    private FileService fileService;

    public List<ArticleListVO> hot(int limit) {
        checkLimit(limit);
        QueryWrapper<Article> query = publicQuery();
        // 排名按已经同步到数据库的浏览量；展示的数量优先使用Redis最新值。
        query.orderByDesc("visit_count", "id").last("LIMIT " + limit);
        return toViews(articleMapper.selectList(query));
    }

    public List<ArticleListVO> recommend(int limit) {
        checkLimit(limit);
        QueryWrapper<Article> query = publicQuery();
        query.eq("is_top", 1).orderByDesc("create_time", "id").last("LIMIT " + limit);
        return toViews(articleMapper.selectList(query));
    }

    public List<ArticleListVO> random(int limit) {
        checkLimit(limit);
        // 小型博客采用RAND()；大表时再改采样策略。limit先校验，SQL使用参数绑定。
        return toViews(articleMapper.selectRandomArticles(1, limit));
    }

    public List<ArticleListVO> related(Long categoryId, Long articleId, int limit) {
        checkLimit(limit);
        if (categoryId == null || categoryId <= 0 || articleId == null || articleId <= 0) {
            throw new BusinessException("文章和分类编号必须大于0");
        }
        Article source = articleMapper.selectById(articleId);
        if (source == null || !Integer.valueOf(1).equals(source.getStatus())
                || !categoryId.equals(source.getCategoryId())) {
            throw new BusinessException("文章不存在或分类不匹配");
        }
        QueryWrapper<Article> query = publicQuery();
        query.eq("category_id", categoryId).ne("id", articleId)
                .orderByDesc("create_time", "id").last("LIMIT " + limit);
        return toViews(articleMapper.selectList(query));
    }

    public Page<ArticleListVO> archive(int page, int pageSize, Integer year, Integer month) {
        if (page < 1 || pageSize < 1 || pageSize > 100) {
            throw new BusinessException("页码须大于0，每页数量须为1至100");
        }
        if (year == null && month != null) throw new BusinessException("按月份筛选时必须提供年份");
        QueryWrapper<Article> query = publicQuery();
        if (year != null) {
            if (year < 1970 || year > 2100 || (month != null && (month < 1 || month > 12))) {
                throw new BusinessException("年份或月份不合法");
            }
            LocalDate start = LocalDate.of(year, month == null ? 1 : month, 1);
            LocalDate end = month == null ? start.plusYears(1) : start.plusMonths(1);
            ZoneId zone = ZoneId.of("Asia/Shanghai");
            query.ge("create_time", Date.from(start.atStartOfDay(zone).toInstant()));
            query.lt("create_time", Date.from(end.atStartOfDay(zone).toInstant()));
        }
        query.orderByDesc("create_time", "id");
        Page<Article> articles = new Page<>(page, pageSize);
        articleMapper.selectPage(articles, query);
        Page<ArticleListVO> result = new Page<>(page, pageSize, articles.getTotal());
        result.setRecords(toViews(articles.getRecords()));
        return result;
    }

    private QueryWrapper<Article> publicQuery() {
        QueryWrapper<Article> query = new QueryWrapper<>();
        query.select("id", "article_title", "article_cover", "category_id", "visit_count", "create_time");
        query.eq("status", 1);
        return query;
    }

    private void checkLimit(int limit) {
        if (limit < 1 || limit > 20) throw new BusinessException("推荐数量须为1至20");
    }

    private List<ArticleListVO> toViews(List<Article> articles) {
        List<ArticleListVO> result = new ArrayList<>();
        Map<Long, String> categoryNames = new HashMap<>();
        for (Article article : articles) {
            ArticleListVO vo = new ArticleListVO();
            vo.setId(article.getId());
            vo.setArticleTitle(article.getArticleTitle());
            vo.setCategoryId(article.getCategoryId());
            vo.setCreateTime(article.getCreateTime());
            vo.setCategoryName("未分类");
            Long categoryId = article.getCategoryId();
            if (categoryId != null) {
                if (!categoryNames.containsKey(categoryId)) {
                    Category category = categoryMapper.selectById(categoryId);
                    categoryNames.put(categoryId, category == null ? "未分类" : category.getCategoryName());
                }
                vo.setCategoryName(categoryNames.get(categoryId));
            }
            Long count = redisCache.get("blog:article:visit:" + article.getId(), Long.class);
            if (count == null) count = article.getVisitCount();
            vo.setVisitCount(count == null ? 0L : count);
            String cover = article.getArticleCover();
            if (cover == null || cover.isBlank()) {
                vo.setArticleCover("");
            } else if (cover.startsWith("https://") || cover.startsWith("http://")) {
                vo.setArticleCover(cover);
            } else {
                vo.setArticleCover(fileService.createPreviewUrl(cover));
            }
            result.add(vo);
        }
        return result;
    }
}
