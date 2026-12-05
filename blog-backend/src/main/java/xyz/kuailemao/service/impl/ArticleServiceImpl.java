package xyz.kuailemao.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import xyz.kuailemao.domain.DTO.ArticleAddDTO;
import xyz.kuailemao.domain.DTO.ArticleUpdateDTO;
import xyz.kuailemao.domain.entity.Article;
import xyz.kuailemao.domain.entity.ArticleTag;
import xyz.kuailemao.domain.entity.Category;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.ArticleDetailVO;
import xyz.kuailemao.domain.vo.ArticleListVO;
import xyz.kuailemao.exceptions.BusinessException;
import xyz.kuailemao.mapper.ArticleMapper;
import xyz.kuailemao.mapper.ArticleTagMapper;
import xyz.kuailemao.mapper.CategoryMapper;
import xyz.kuailemao.mapper.TagMapper;
import xyz.kuailemao.service.ArticleService;
import xyz.kuailemao.utils.RedisCache;
import xyz.kuailemao.utils.SecurityUtils;

import java.util.*;
import java.util.concurrent.TimeUnit;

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

    @Resource
    private TagMapper tagMapper;

    @Resource
    private ArticleTagMapper articleTagMapper;

    @Resource
    private SecurityUtils securityUtils;

    @Resource
    private RedisCache redisCache;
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
    public ResponseResult<ArticleDetailVO> getArticleDetail(Long id) {

        // 编号必须是正数
        if (id == null || id <= 0) {
            return ResponseResult.failure("文章编号参数错误");
        }

        // 每篇文章使用不同的缓存名称
        String cacheKey = "blog:article:detail:" + id;
        ArticleDetailVO articleDetailVO = redisCache.get(cacheKey, ArticleDetailVO.class);
        if (articleDetailVO != null) {
            return ResponseResult.success(articleDetailVO);
        }


        Article article = articleMapper.selectById(id);

// 查不到文章
        if (article == null) {
            return ResponseResult.failure("文章不存在或已下架");
        }

// 状态为空，或者不是公开状态，都不能返回
        if (article.getStatus() == null || article.getStatus() != 1) {
            return ResponseResult.failure("文章不存在或已下架");
        }

        articleDetailVO = new ArticleDetailVO();

        articleDetailVO.setId(article.getId());
        articleDetailVO.setArticleTitle(article.getArticleTitle());
        articleDetailVO.setArticleCover(article.getArticleCover());
        articleDetailVO.setArticleContent(article.getArticleContent());
        articleDetailVO.setCategoryId(article.getCategoryId());
        articleDetailVO.setVisitCount(article.getVisitCount());
        articleDetailVO.setCreateTime(article.getCreateTime());
        articleDetailVO.setArticleType(article.getArticleType());
        articleDetailVO.setUpdateTime(article.getUpdateTime());
        // 先设置默认分类名称
        articleDetailVO.setCategoryName("未分类");
        // 有分类编号时，再去查询分类
        if (article.getCategoryId() != null) {
            Category category =
                    categoryMapper.selectById(article.getCategoryId());
            // 查到分类，才取出分类名称
            if (category != null) {
                articleDetailVO.setCategoryName(category.getCategoryName());
            }
        }
       // 只把查询成功、允许公开查看的详情存入缓存
        redisCache.set(
                cacheKey,
                articleDetailVO,
                5,
                TimeUnit.MINUTES
        );
        return ResponseResult.success(articleDetailVO);

    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public ResponseResult<Void> addArticle(ArticleAddDTO articleAddDTO) {

        Long currentUserId = securityUtils.getCurrentUserId();

        if (currentUserId == null) {
            return ResponseResult.failure("请先登录");
        }
        if(articleAddDTO == null)
            return ResponseResult.failure("参数错误");
        if(categoryMapper.selectById(articleAddDTO.getCategoryId()) == null)
            return ResponseResult.failure("分类不存在");

        Set<Long> tagIdSet = new HashSet<>();
        if (articleAddDTO.getTagIds() != null) {
            for (Long tagId : articleAddDTO.getTagIds()) {
                //是否存在
                if (tagMapper.selectById(tagId) == null) {
                    return ResponseResult.failure("标签不存在");
                }
                //是否重复
                if(!tagIdSet.add(tagId))
                    return ResponseResult.failure("标签重复");
            }
        }


        Article article = new Article();

        article.setUserId(currentUserId);
        // 新文章的初始值
        article.setIsTop(0);
        article.setVisitCount(0L);
        article.setIsDeleted(0);
        article.setArticleTitle(articleAddDTO.getArticleTitle());
        article.setArticleCover(articleAddDTO.getArticleCover());
        article.setArticleContent(articleAddDTO.getArticleContent());
        article.setCategoryId(articleAddDTO.getCategoryId());
        article.setArticleType(articleAddDTO.getArticleType());
        article.setStatus(articleAddDTO.getStatus());
        article.setCreateTime(new Date());
        article.setUpdateTime(new Date());

        String cover = articleAddDTO.getArticleCover();
        if (cover == null) {
            cover = "";
        }
        article.setArticleCover(cover);

        int result = articleMapper.insert(article);
        if(result<=0)
            throw new BusinessException("保存文章失败");
         Long articleId = article.getId();

         if (articleAddDTO.getTagIds() != null) {
             for (Long tagId : articleAddDTO.getTagIds()) {
                 ArticleTag articleTag = new ArticleTag();
                 articleTag.setArticleId(articleId);
                 articleTag.setTagId(tagId);
                 articleTag.setCreateTime(new Date());
                 articleTag.setIsDeleted(0);
                  int result2 = articleTagMapper.insert(articleTag);
                  if(result2<=0)
                      throw new BusinessException("保存文章标签失败");

             }
         }

        return ResponseResult.success();
    }

    @Override
    public ResponseResult<Void> updateArticle(ArticleUpdateDTO articleUpdateDTO) {

        if (articleUpdateDTO == null
                || articleUpdateDTO.getId() == null
                || articleUpdateDTO.getId() <= 0) {

            return ResponseResult.failure("文章编号参数错误");
        }

        Long userId = securityUtils.getCurrentUserId();
        if (userId == null) {
            return ResponseResult.failure("请先登录");
        }
        Long articleId = articleUpdateDTO.getId();
        if (articleId == null) {
            return ResponseResult.failure("文章编号参数错误");
        }
        Article article = articleMapper.selectById(articleId);
        if (article == null) {
            return ResponseResult.failure("文章不存在");
        }
        if (!userId.equals(article.getUserId())) {
            return ResponseResult.failure("无权限修改");
        }
        article.setArticleTitle(articleUpdateDTO.getArticleTitle());
        article.setArticleContent(articleUpdateDTO.getArticleContent());
        article.setStatus(articleUpdateDTO.getStatus());
        article.setUpdateTime(new Date());
        int result = articleMapper.updateById(article);
        if(result<=0)
            throw new BusinessException("修改文章失败");

        //更新缓存
        String cacheKey = "blog:article:detail:" + article.getId();
        redisCache.delete(cacheKey);
        return ResponseResult.success();
    }

    @Override
    public ResponseResult<Void> deleteArticle(Long id) {
        Long userId = securityUtils.getCurrentUserId();
        if (userId == null) {
            return ResponseResult.failure("请先登录");
        }
        if (id == null || id <= 0) {
            return ResponseResult.failure("文章编号参数错误");
        }
        Article article = articleMapper.selectById(id);
        if (article == null) {
            return ResponseResult.failure("文章不存在");
        }
        if (!userId.equals(article.getUserId())) {
            return ResponseResult.failure("无权限删除");
        }
        int result = articleMapper.deleteById(id);
        if (result <= 0) {
            throw new BusinessException("删除文章失败");
        }
        //更新缓存
        String cacheKey = "blog:article:detail:" + article.getId();
        redisCache.delete(cacheKey);
        return ResponseResult.success();
    }
}
