package xyz.kuailemao.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import xyz.kuailemao.domain.entity.Article;
import xyz.kuailemao.domain.entity.Category;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.ArticleListVO;
import xyz.kuailemao.mapper.ArticleMapper;
import xyz.kuailemao.mapper.CategoryMapper;
import xyz.kuailemao.service.ArticleService;

import java.util.ArrayList;
import java.util.List;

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

    @Resource
    private ArticleMapper articleMapper;

    @Resource
    private CategoryMapper categoryMapper;
    @Override
    public ResponseResult<?> listArticle(Integer page, Integer pageSize, Long categoryId, String keyword) {
       if(page==null||page<1)
       {
           return ResponseResult.failure("页码参数错误");
       }
        if(pageSize == null||pageSize<1 || pageSize>100)
        {
            return ResponseResult.failure("页大小参数错误");
        }
        Page<Article> articlePage = new Page<>(page, pageSize);
        //准备查询条件
        QueryWrapper<Article> condition = new QueryWrapper<>();
        //只展示公开文章
        condition.eq("status",1);
        //如果传了分类编号，就按分类编号查
        if(categoryId != null)
        {
            condition.eq("category_id", categoryId);
        }
        //如果传了关键词，按关键词进行模糊搜索
        if(keyword !=null&&!keyword.trim().isEmpty())
        {
            condition.like("article_title", keyword.trim());
        }
        //按时间排序
        condition.orderByDesc("create_time");
        //创建时间相同按编号排序
        condition.orderByDesc("id");
        //执行分页查询
        articleMapper.selectPage(articlePage, condition);
        // 准备一个列表，存放转换后的文章
        List<ArticleListVO> voList = new ArrayList<>();
        for (Article article : articlePage.getRecords())
        {
            ArticleListVO articleVO = new  ArticleListVO();
            articleVO.setId(article.getId());
            articleVO.setArticleTitle(article.getArticleTitle());
            articleVO.setArticleCover(article.getArticleCover());
            articleVO.setCategoryId(article.getCategoryId());
            articleVO.setVisitCount(article.getVisitCount());
            articleVO.setCreateTime(article.getCreateTime());
            // 先设置默认分类名称
            articleVO.setCategoryName("未分类");
            // 有分类编号时，再去查询分类
            if (article.getCategoryId() != null) {
                Category category =
                        categoryMapper.selectById(article.getCategoryId());
                // 查到分类，才取出分类名称
                if (category != null) {
                    articleVO.setCategoryName(category.getCategoryName());
                }
            }
            // 将这一篇文章的返回对象加入列表
            voList.add(articleVO);
        }
        // 创建新的分页对象，保留原查询的分页信息
        Page<ArticleListVO> articlePageVO = new Page<>(
                articlePage.getCurrent(),
                articlePage.getSize(),
                articlePage.getTotal()
        );
        // 把转换后的文章列表放进去
        articlePageVO.setRecords(voList);
        return ResponseResult.success(articlePageVO);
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
