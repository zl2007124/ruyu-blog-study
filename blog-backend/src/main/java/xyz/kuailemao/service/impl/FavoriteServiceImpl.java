package xyz.kuailemao.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import xyz.kuailemao.domain.entity.Article;
import xyz.kuailemao.domain.entity.Favorite;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.FavoriteListVO;
import xyz.kuailemao.exceptions.BusinessException;
import xyz.kuailemao.mapper.ArticleMapper;
import xyz.kuailemao.mapper.FavoriteMapper;
import xyz.kuailemao.service.FavoriteService;
import xyz.kuailemao.service.FileService;
import xyz.kuailemao.utils.SecurityUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class FavoriteServiceImpl implements FavoriteService {

    @Resource
    private SecurityUtils securityUtils;
    @Resource
    private ArticleMapper articleMapper;
    @Resource
    private FavoriteMapper favoriteMapper;
    @Resource
    private FileService fileService;


    @Override
    public ResponseResult<Void> favoriteArticle(Long articleId) {
        Long userId = requireCurrentUser();
        requireArticleId(articleId);
        requirePublicArticle(articleId);

        if (activateExistingFavorite(userId, articleId)) {
            return ResponseResult.success();
        }

        Favorite favorite = new Favorite();
        favorite.setUserId(userId);
        favorite.setType(1);
        favorite.setTypeId(articleId);
        favorite.setIsCheck(1);
        favorite.setIsDeleted(0);
        favorite.setCreateTime(new Date());

        int rows;
        try {
            rows = favoriteMapper.insert(favorite);
        } catch (DuplicateKeyException e) {
            // 另一请求可能刚插入同一关系，复查或恢复它，不再重复插入。
            if (activateExistingFavorite(userId, articleId)) {
                return ResponseResult.success();
            }
            throw e;
        }
        if (rows != 1) {
            throw new BusinessException("收藏失败");
        }
        return ResponseResult.success();
    }

    @Override
    public ResponseResult<Void> cancelFavoriteArticle(Long articleId) {
        Long userId = requireCurrentUser();
        requireArticleId(articleId);

        // 文章下架或删除后仍允许取消本人关系，不修改收藏时间。
        UpdateWrapper<Favorite> update = ownUpdate(userId, articleId);
        update.eq("is_check", 1);
        update.eq("is_deleted", 0);
        update.set("is_check", 0);
        favoriteMapper.update(null, update);
        return ResponseResult.success();
    }

    @Override
    public ResponseResult<Boolean> isFavoriteArticle(Long articleId) {
        Long userId = requireCurrentUser();
        requireArticleId(articleId);
        requirePublicArticle(articleId);
        return ResponseResult.success(hasEffectiveFavorite(userId, articleId));
    }

    @Override
    public ResponseResult<Page<FavoriteListVO>> listMyFavorites(Integer page, Integer pageSize) {
        Long userId = requireCurrentUser();
        if(page == null || pageSize == null||pageSize < 1 || pageSize > 100||page < 1)
          throw new BusinessException("分页参数错误");
        List<FavoriteListVO> favoriteList = new ArrayList<>();
        Page<Favorite> favoritePage = new Page<>(page, pageSize);
        QueryWrapper<Favorite> condition = new QueryWrapper<>();
        condition.eq("user_id", userId);
        condition.eq("type", 1);
        condition.eq("is_check", 1);
        condition.eq("is_deleted", 0);
        condition.orderByDesc("create_time");
        condition.orderByDesc("id");
        favoriteMapper.selectPage(favoritePage, condition);

        Page<FavoriteListVO> resultPage = new Page<>(
                favoritePage.getCurrent(),
                favoritePage.getSize(),
                favoritePage.getTotal()
        );
       if(favoritePage.getRecords().isEmpty())
       {
           resultPage.setRecords(favoriteList);
           return ResponseResult.success(resultPage);
       }
       List<Long> articleIds = favoritePage.getRecords().stream().map(Favorite::getTypeId).toList();
       QueryWrapper<Article> articleCondition = new QueryWrapper<>();
        articleCondition.select("id", "article_title", "article_cover");
        articleCondition.in("id", articleIds);
        articleCondition.eq("status", 1);
        List<Article> articles = articleMapper.selectList(articleCondition);
        Map<Long, Article> articleMap = articles.stream().collect(Collectors.toMap(Article::getId, article -> article));
        for(Favorite favorite : favoritePage.getRecords())
        {
            FavoriteListVO vo = new FavoriteListVO();
            vo.setId(favorite.getId());
            vo.setArticleId(favorite.getTypeId());

            vo.setAvailable(false);
            vo.setArticleTitle("文章已不可用");
            vo.setArticleCover("");

            if(articleMap.containsKey(favorite.getTypeId())) {
                vo.setArticleTitle(articleMap.get(favorite.getTypeId()).getArticleTitle());
                vo.setAvailable(true);

                String cover = articleMap.get(favorite.getTypeId()).getArticleCover();
                if (cover != null && !cover.isBlank()) {
                    if (!cover.startsWith("http://")
                            && !cover.startsWith("https://")) {
                        cover = fileService.createPreviewUrl(cover);
                    }
                    vo.setArticleCover(cover);
                }
            }
            vo.setFavoriteTime(favorite.getCreateTime());

            favoriteList.add(vo);
        }
        resultPage.setRecords(favoriteList);
        return ResponseResult.success(resultPage);
    }

    private boolean activateExistingFavorite(Long userId, Long articleId) {
        UpdateWrapper<Favorite> update = ownUpdate(userId, articleId);
        // 已有效的记录不匹配，防止重复收藏或并发恢复反复刷新收藏时间。
        update.apply("(is_check = {0} OR is_deleted = {1})", 0, 1);
        update.set("is_check", 1);
        update.set("is_deleted", 0);
        update.set("create_time", new Date());
        int rows = favoriteMapper.update(null, update);
        if (rows == 1) {
            return true;
        }
        return hasEffectiveFavorite(userId, articleId);
    }

    private boolean hasEffectiveFavorite(Long userId, Long articleId) {
        QueryWrapper<Favorite> condition = new QueryWrapper<>();
        condition.eq("user_id", userId);
        condition.eq("type", 1);
        condition.eq("type_id", articleId);
        condition.eq("is_check", 1);
        condition.eq("is_deleted", 0);
        return favoriteMapper.selectCount(condition) > 0;
    }

    private UpdateWrapper<Favorite> ownUpdate(Long userId, Long articleId) {
        UpdateWrapper<Favorite> update = new UpdateWrapper<>();
        update.eq("user_id", userId);
        update.eq("type", 1);
        update.eq("type_id", articleId);
        return update;
    }

    private Long requireCurrentUser() {
        Long userId = securityUtils.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException("请先登录");
        }
        return userId;
    }

    private void requireArticleId(Long articleId) {
        if (articleId == null || articleId <= 0) {
            throw new BusinessException("文章编号参数错误");
        }
    }

    private void requirePublicArticle(Long articleId) {
        QueryWrapper<Article> condition = new QueryWrapper<>();
        condition.select("id", "status");
        condition.eq("id", articleId);
        Article article = articleMapper.selectOne(condition);
        if (article == null || !Integer.valueOf(1).equals(article.getStatus())) {
            throw new BusinessException("文章不存在或不是公开状态");
        }
    }
}
