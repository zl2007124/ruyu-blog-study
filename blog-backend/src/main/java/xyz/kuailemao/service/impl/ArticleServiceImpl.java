package xyz.kuailemao.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import xyz.kuailemao.domain.DTO.*;
import xyz.kuailemao.domain.entity.Article;
import xyz.kuailemao.domain.entity.ArticleTag;
import xyz.kuailemao.domain.entity.Category;
import xyz.kuailemao.domain.entity.Tag;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.ArticleBackVO;
import xyz.kuailemao.domain.vo.ArticleDetailVO;
import xyz.kuailemao.domain.vo.ArticleEditVO;
import xyz.kuailemao.domain.vo.ArticleListVO;
import xyz.kuailemao.exceptions.BusinessException;
import xyz.kuailemao.mapper.ArticleMapper;
import xyz.kuailemao.mapper.ArticleTagMapper;
import xyz.kuailemao.mapper.CategoryMapper;
import xyz.kuailemao.mapper.TagMapper;
import xyz.kuailemao.service.ArticleService;
import xyz.kuailemao.service.FileService;
import xyz.kuailemao.utils.RedisCache;
import xyz.kuailemao.utils.SecurityUtils;

import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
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

    @Resource
    private FileService fileService;

    @Override
    public ResponseResult<Page<ArticleBackVO>> listBackArticle(ArticleQueryDTO dto) {
        Page<Article> articlePage = queryBackArticlePage(dto);
        Page<ArticleBackVO> result = convertBackArticlePage(articlePage);
        return ResponseResult.success(result);
    }

    private Page<Article> queryBackArticlePage(ArticleQueryDTO dto) {
        Integer page = dto.getPage();
        Integer pageSize = dto.getPageSize();
        String keyword = dto.getKeyword();
        Long categoryId = dto.getCategoryId();
        Integer status = dto.getStatus();

        Page<Article> articlePage = new Page<>(page, pageSize);

        QueryWrapper<Article> condition = new QueryWrapper<>();

        condition.select(
                "id", "user_id", "article_title", "article_cover",
                "category_id", "article_type", "is_top", "status",
                "visit_count", "create_time", "update_time"
        );

        applyArticleKeyword(condition, keyword);
        if (categoryId != null) {
            condition.eq("category_id", categoryId);
        }

        if (status != null) {
            condition.eq("status", status);
        }

        condition.orderByDesc("create_time");
        condition.orderByDesc("id");

        articleMapper.selectPage(articlePage, condition);

        return articlePage;
    }
    private Page<ArticleBackVO> convertBackArticlePage(
            Page<Article> articlePage) {

        List<ArticleBackVO> records = new ArrayList<>();
        Map<Long, String> categoryNames = new HashMap<>();

        for (Article article : articlePage.getRecords()) {
            ArticleBackVO vo = new ArticleBackVO();

            vo.setId(article.getId());
            vo.setUserId(article.getUserId());
            vo.setArticleTitle(article.getArticleTitle());
            vo.setCategoryId(article.getCategoryId());
            vo.setArticleType(article.getArticleType());
            vo.setIsTop(article.getIsTop());
            vo.setStatus(article.getStatus());
            vo.setCreateTime(article.getCreateTime());
            vo.setUpdateTime(article.getUpdateTime());

            String cover = article.getArticleCover();
            String coverUrl = getCoverUrl(cover);
            vo.setArticleCover(coverUrl);

            Long categoryId = article.getCategoryId();
            String categoryName = "未分类";

            if (categoryId != null) {
                if (!categoryNames.containsKey(categoryId)) {
                    Category category = categoryMapper.selectById(categoryId);

                    String name = "未分类";
                    if (category != null) {
                        name = category.getCategoryName();
                    }

                    categoryNames.put(categoryId, name);
                }

                categoryName = categoryNames.get(categoryId);
            }

            vo.setCategoryName(categoryName);

            String visitKey = "blog:article:visit:" + article.getId();
            Long visitCount = redisCache.get(visitKey, Long.class);

            if (visitCount == null) {
                visitCount = article.getVisitCount();
            }
            if (visitCount == null) {
                visitCount = 0L;
            }

            vo.setVisitCount(visitCount);

            records.add(vo);
        }

        Page<ArticleBackVO> result = new Page<>(
                articlePage.getCurrent(),
                articlePage.getSize(),
                articlePage.getTotal()
        );

        result.setRecords(records);
        return result;
    }

    private void applyArticleKeyword(QueryWrapper<Article> condition,String keyword)
    {
        if(keyword==null)
            return;
        String searchKeyword = keyword.trim();
        if(searchKeyword.isEmpty())
            return;
        if(searchKeyword.length()>50)
            throw new BusinessException("关键词长度不能超过50");
        String keywordPattern = "%" + searchKeyword + "%";
        condition.apply(
                "(article_title LIKE {0} OR article_content LIKE {1})",
                keywordPattern,
                keywordPattern
        );
    }

    @Override
    public ResponseResult<?> listArticle(Integer page, Integer pageSize, Long categoryId, String keyword, Long tagId) {
       if(page==null||page<1)
       {
           return ResponseResult.failure("页码参数错误");
       }
        if(pageSize == null||pageSize<1 || pageSize>100)
        {
            return ResponseResult.failure("页大小参数错误");
        }
        if (tagId != null && tagId <= 0) {
            return ResponseResult.failure("标签编号必须大于0");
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
            applyArticleKeyword(condition, keyword);
        }
        if (tagId != null) {
            // 标签参数单独绑定；只检查是否存在关联，不展开关联行，避免文章重复。
            String tagFilter = """
                    EXISTS (
                        SELECT 1
                        FROM t_article_tag rel
                        INNER JOIN t_tag tag ON tag.id = rel.tag_id
                        WHERE rel.article_id = t_article.id
                          AND rel.tag_id = {0}
                          AND rel.is_deleted = 0
                          AND tag.is_deleted = 0
                    )
                    """;
            condition.apply(tagFilter, tagId);
        }
        /*置顶*/
        condition.orderByDesc("is_top");
        //按时间排序
        condition.orderByDesc("create_time");
        //创建时间相同按编号排序
        condition.orderByDesc("id");
        //执行分页查询
        articleMapper.selectPage(articlePage, condition);
        //提前查询文章分类
        Map<Long, String> categoryNames = new HashMap<>();

        for (Article article : articlePage.getRecords()) {

            Long categoryId1 = article.getCategoryId();

            if (categoryId1 != null
                    && !categoryNames.containsKey(categoryId1)) {

                Category category = categoryMapper.selectById(categoryId1);

                String categoryName = "未分类";

                if (category != null) {
                    categoryName = category.getCategoryName();
                }

                categoryNames.put(categoryId1, categoryName);
            }
        }
        // 准备一个列表，存放转换后的文章
        List<ArticleListVO> voList = new ArrayList<>();
        for (Article article : articlePage.getRecords())
        {
            ArticleListVO articleVO = new  ArticleListVO();
            articleVO.setId(article.getId());
            articleVO.setArticleTitle(article.getArticleTitle());
            String cover = article.getArticleCover();
            String coverUrl = getCoverUrl(cover);
            articleVO.setArticleCover(coverUrl);
            articleVO.setCategoryId(article.getCategoryId());
            // 1. 读取这篇文章在 Redis 中的最新浏览量
            String visitKey = "blog:article:visit:" + article.getId();
            Long visitCount = redisCache.get(visitKey, Long.class);

            // 2. Redis 没有计数，就使用数据库中的数量
            if (visitCount == null) {
                visitCount = article.getVisitCount();
            }
            // 3. 数据库中也没有数量，按0处理
            if (visitCount == null) {
                visitCount = 0L;
            }
            // 4. 放入返回对象
            articleVO.setVisitCount(visitCount);
            articleVO.setCreateTime(article.getCreateTime());
            // 先设置默认分类名称
            articleVO.setCategoryName("未分类");
            // 有分类编号时，再去查询分类
            if (article.getCategoryId() != null) {
                String categoryName = categoryNames.get(article.getCategoryId());
                // 查到分类，才取出分类名称
                if (categoryName != null) {
                    articleVO.setCategoryName(categoryName);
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
        QueryWrapper<Article> visibleCondition = new QueryWrapper<>();
        visibleCondition.select("id", "status");
        visibleCondition.eq("id", id);

        Article currentArticle = articleMapper.selectOne(visibleCondition);

        if (currentArticle == null
                || !Integer.valueOf(1).equals(currentArticle.getStatus())) {
            return ResponseResult.failure("文章不存在或已下架");
        }

        // 每篇文章使用不同的缓存名称
        String cacheKey = "blog:article:detail:" + id;
        ArticleDetailVO articleDetailVO = redisCache.get(cacheKey, ArticleDetailVO.class);
        if (articleDetailVO != null) {
            // 缓存中保存的是文件名
            String cover = articleDetailVO.getArticleCover();
            // 返回前生成临时访问地址
            String coverUrl = getCoverUrl(cover);

            articleDetailVO.setArticleCover(coverUrl);

            // 封面处理成功后再计数，避免签名失败也增加浏览量。
            Long visitCount = increaseArticleVisit(id);
            articleDetailVO.setVisitCount(visitCount);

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
            String cover = articleDetailVO.getArticleCover();
            String coverUrl = getCoverUrl(cover);

            articleDetailVO.setArticleCover(coverUrl);

            Long visitCount = increaseArticleVisit(id);
            articleDetailVO.setVisitCount(visitCount);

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
         // 读取请求中的封面文件名
        String cover = articleAddDTO.getArticleCover();

         // 没填封面，统一保存为空字符串
        if (cover == null || cover.isBlank()) {
            cover = "";
        }

        // 检查封面是否属于当前用户，以及文件是否存在
        fileService.validateImageOwner(cover);

        Article article = new Article();

        article.setUserId(currentUserId);
        // 新文章的初始值
        article.setIsTop(0);
        article.setVisitCount(0L);
        article.setIsDeleted(0);
        article.setArticleTitle(articleAddDTO.getArticleTitle());
        article.setArticleCover(cover);
        article.setArticleContent(articleAddDTO.getArticleContent());
        article.setCategoryId(articleAddDTO.getCategoryId());
        article.setArticleType(articleAddDTO.getArticleType());
        article.setStatus(articleAddDTO.getStatus());
        article.setCreateTime(new Date());
        article.setUpdateTime(new Date());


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
    @Transactional(rollbackFor = Exception.class)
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
        Long categoryId = articleUpdateDTO.getCategoryId();

        if (categoryId != null) {
            Category category = categoryMapper.selectById(categoryId);

            if (category == null) {
                throw new BusinessException("分类不存在或已删除");
            }
        }
        List<Long> tagIds = articleUpdateDTO.getTagIds();
        Set<Long> checkedTagIds = new HashSet<>();

        if (tagIds != null) {
            for (Long tagId : tagIds) {
                if (tagId == null || tagId <= 0) {
                    throw new BusinessException("标签编号不合法");
                }

                boolean firstAppearance = checkedTagIds.add(tagId);

                if (!firstAppearance) {
                    throw new BusinessException("标签不能重复");
                }

                Tag tag = tagMapper.selectById(tagId);

                if (tag == null) {
                    throw new BusinessException("标签不存在或已删除");
                }
            }
        }
        String cover = articleUpdateDTO.getArticleCover();
         // 传了这个字段，才处理封面
        if (cover != null) {
            if (cover.isBlank()) {
                cover = "";
            }
            // 新封面必须属于当前用户，而且文件存在
            // 空字符串表示清除，校验方法会直接放行
            fileService.validateImageOwner(cover);
            article.setArticleCover(cover);
        }
        article.setArticleTitle(articleUpdateDTO.getArticleTitle());
        article.setArticleContent(articleUpdateDTO.getArticleContent());
        article.setStatus(articleUpdateDTO.getStatus());
        article.setUpdateTime(new Date());
        //排除文章浏览量
        UpdateWrapper<Article> update = new UpdateWrapper<>();
        update.eq("id", articleId);
        update.eq("user_id", userId);
        update.set("article_title", article.getArticleTitle());
        update.set("article_content", article.getArticleContent());
        update.set("status", article.getStatus());
        if (!Integer.valueOf(1).equals(articleUpdateDTO.getStatus())) {
            update.set("is_top", 0);
        }
        update.set("update_time", article.getUpdateTime());

        if (cover != null) {
            update.set("article_cover", cover);
        }
        if (categoryId != null) {
            update.set("category_id", categoryId);
        }
        Integer articleType = articleUpdateDTO.getArticleType();

        if (articleType != null) {
            update.set("article_type", articleType);
        }
        int result = articleMapper.update(null, update);
        if(result<=0)
            throw new BusinessException("修改文章失败");
        syncArticleTags(articleId, tagIds);
        // 先登记动作，等文章和标签事务提交成功后才删除缓存。
        evictArticleCacheAfterCommit(articleId);
        return ResponseResult.success();
    }

    /** 仅在事务内调用：提交成功后清理详情缓存，回滚时不执行。 */
    private void evictArticleCacheAfterCommit(Long articleId) {
        TransactionSynchronization callback = new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                String cacheKey = "blog:article:detail:" + articleId;
                try {
                    redisCache.delete(cacheKey);
                } catch (DataAccessException e) {
                    // 数据库已经提交，缓存失败不能再被当成保存失败或声称回滚。
                    log.error("文章{}已提交，但详情缓存清理失败，异常类型：{}",
                            articleId, e.getClass().getSimpleName());
                }
            }
        };
        TransactionSynchronizationManager.registerSynchronization(callback);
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

    @Override
    public ResponseResult<ArticleEditVO> getArticleForEdit(Long id) {
        Long userId = securityUtils.getCurrentUserId();
        if (userId == null) {
            return ResponseResult.failure("请先登录");
        }
        if (id == null || id <= 0) {
            return ResponseResult.failure("文章编号参数错误");
        }
        Article article = articleMapper.selectById(id);
        if (article == null || !userId.equals(article.getUserId())) {
            return ResponseResult.failure("文章不存在或无权限编辑");
        }

        QueryWrapper<ArticleTag> condition = new QueryWrapper<>();
        condition.eq("article_id",id);
        condition.orderByAsc("id");

        List<ArticleTag> relations = articleTagMapper.selectList(condition);
        List<Long> tagIds = new ArrayList<>();

        for(ArticleTag relation : relations){
            Long tagId = relation.getTagId();
            if(tagId ==null||tagIds.contains(tagId)) {
                continue;
            }

            Tag tag = tagMapper.selectById(tagId);

            if(tag!=null){
                tagIds.add(tagId);
            }

        }
        ArticleEditVO vo = new ArticleEditVO();
        vo.setId(article.getId());
        vo.setArticleTitle(article.getArticleTitle());
        vo.setArticleContent(article.getArticleContent());
        vo.setCategoryId(article.getCategoryId());
        vo.setArticleType(article.getArticleType());
        vo.setIsTop(article.getIsTop());
        vo.setStatus(article.getStatus());
        vo.setTagIds(tagIds);

        String cover = article.getArticleCover();
        String coverUrl = getCoverUrl(cover);

        vo.setArticleCover(cover);
        vo.setArticleCoverUrl(coverUrl);

        return ResponseResult.success(vo);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResponseResult<Void> updateArticleTop(ArticleTopDTO articleTopDTO) {
        Article article = getOwnArticleForChange(articleTopDTO.getId());
        Integer isTop =  articleTopDTO.getIsTop();

        if(Integer.valueOf(1).equals(isTop)
            &&!Integer.valueOf(1).equals(article.getStatus())) {
            throw new BusinessException("文章已下架，不能置顶");
        }

        if(isTop.equals(article.getIsTop())){
            return ResponseResult.success();
        }

        UpdateWrapper<Article> update = new UpdateWrapper<>();
        update.eq("id",article.getId());
        update.eq("user_id",article.getUserId());

        update.set("is_top",isTop);
        update.set("update_time",new Date());
        if (Integer.valueOf(1).equals(isTop)) {
            update.eq("status", 1);
        }
        int rows = articleMapper.update(null,update);

        if(rows !=1){
            throw new BusinessException("文章状态已变化，请刷新后重试");
        }

        evictArticleCacheAfterCommit(article.getId());
        return ResponseResult.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResponseResult<Void> updateArticleStatus(ArticleStatusDTO dto) {
        Article article = getOwnArticleForChange(dto.getId());
        Integer status = dto.getStatus();

        boolean sameStatus = status.equals(article.getStatus());
        boolean publicStatus = Integer.valueOf(1).equals(status);
        boolean alreadyNotTop = Integer.valueOf(0).equals(article.getIsTop());

        if (sameStatus && (publicStatus || alreadyNotTop)) {
            return ResponseResult.success();
        }

        UpdateWrapper<Article> update = new UpdateWrapper<>();
        update.eq("id", article.getId());
        update.eq("user_id", article.getUserId());

        update.set("status", status);
        update.set("update_time", new Date());

        if (!publicStatus) {
            update.set("is_top", 0);
        }

        int rows = articleMapper.update(null, update);

        if (rows != 1) {
            throw new BusinessException("文章状态已变化，请刷新后再试");
        }

        evictArticleCacheAfterCommit(article.getId());

        return ResponseResult.success();
    }
    private Article getOwnArticleForChange(Long id) {
        Long userId = securityUtils.getCurrentUserId();

        if (userId == null) {
            throw new BusinessException("请先登录");
        }

        if (id == null || id <= 0) {
            throw new BusinessException("文章编号参数错误");
        }

        Article article = articleMapper.selectById(id);

        if (article == null || !userId.equals(article.getUserId())) {
            throw new BusinessException("文章不存在或无权操作");
        }

        return article;
    }

    private String getCoverUrl(String cover) {

        // 没有封面
        if (cover == null || cover.isBlank()) {
            return "";
        }

        // 兼容数据库里原来保存的完整图片地址
        if (cover.startsWith("http://")
                || cover.startsWith("https://")) {
            return cover;
        }

        // 保存的是 MinIO 文件名，生成临时访问地址
        return fileService.createPreviewUrl(cover);
    }

    private Long increaseArticleVisit(Long articleId){

        String key = "blog:article:visit:" + articleId;
        Long currentCount = redisCache.get(key, Long.class);
        long initialValue = 0L;

        //redis没有计数时才去数据库取
        if (currentCount == null) {
            Article article = articleMapper.selectById(articleId);
            if(article == null|| !Integer.valueOf(1).equals(article.getStatus())){
                throw new BusinessException("文章不存在或已下架");
            }
            if (article.getVisitCount() != null) {
                initialValue = article.getVisitCount();
            }
        }
        // 已有计数时，不会被 initialValue 覆盖
        Long newCount = redisCache.incrementWithInitialValue(key, initialValue);
        if (newCount == null) {
            throw new BusinessException("文章浏览量更新失败");
        }
        return newCount;
    }
    private void syncArticleTags(Long articleId, List<Long> tagIds) {
        if (tagIds == null) {
            return;
        }

        QueryWrapper<ArticleTag> condition = new QueryWrapper<>();
        condition.eq("article_id", articleId);

        articleTagMapper.delete(condition);

        for (Long tagId : tagIds) {
            ArticleTag relation = new ArticleTag();
            relation.setArticleId(articleId);
            relation.setTagId(tagId);
            relation.setCreateTime(new Date());
            relation.setIsDeleted(0);

            int rows = articleTagMapper.insert(relation);

            if (rows != 1) {
                throw new BusinessException("保存文章标签失败");
            }
        }
    }
}
