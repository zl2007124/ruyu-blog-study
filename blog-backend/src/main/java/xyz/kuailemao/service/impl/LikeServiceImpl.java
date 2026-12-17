package xyz.kuailemao.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.Resource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import xyz.kuailemao.domain.entity.Article;
import xyz.kuailemao.domain.entity.Like;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.exceptions.BusinessException;
import xyz.kuailemao.mapper.ArticleMapper;
import xyz.kuailemao.mapper.LikeMapper;
import xyz.kuailemao.service.LikeService;
import xyz.kuailemao.utils.SecurityUtils;

import java.util.Date;

@Service
public class LikeServiceImpl implements LikeService {

    @Resource
    private LikeMapper likeMapper;
    @Resource
    private SecurityUtils securityUtils;
    @Resource
    private ArticleMapper articleMapper;

    @Override
    public ResponseResult<Void> likeArticle(Long articleId) {
        if (articleId == null || articleId <= 0) {
            throw new BusinessException("文章编号参数错误");
        }
        Long userId = securityUtils.getCurrentUserId();
        if (userId == null)
            return ResponseResult.failure("用户未登录");
        Article article = articleMapper.selectById(articleId);
        if (article == null || !Integer.valueOf(1).equals(article.getStatus()) || Integer.valueOf(1).equals(article.getIsDeleted()))
            return ResponseResult.failure("文章不存在");
        QueryWrapper<Like> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId);
        queryWrapper.eq("type_id", articleId);
        queryWrapper.eq("type", 1);
        Like like = likeMapper.selectOne(queryWrapper);
        if (like != null)
            return ResponseResult.success();
        Like newLike = new Like();
        Date date = new Date();
        newLike.setUserId(userId);
        newLike.setTypeId(articleId);
        newLike.setCreateTime(date);
        newLike.setUpdateTime(date);
        newLike.setType(1);
        int rows;

        try {
            rows = likeMapper.insert(newLike);
        } catch (DuplicateKeyException e) {
            Like existingLike = likeMapper.selectOne(queryWrapper);
            if (existingLike != null) {
                return ResponseResult.success();
            }
            throw e;
        }
        if (rows != 1) {
            throw new BusinessException("点赞失败");
        }
        return ResponseResult.success();

    }

    @Override
    public ResponseResult<Void> cancelLikeArticle(Long articleId) {
        if (articleId == null || articleId <= 0)
            throw new BusinessException("文章编号参数错误");
        Long userId = securityUtils.getCurrentUserId();
        if (userId == null)
            return ResponseResult.failure("用户未登录");
        QueryWrapper<Like> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId);
        queryWrapper.eq("type_id", articleId);
        queryWrapper.eq("type", 1);
        likeMapper.delete(queryWrapper);
        return ResponseResult.success();
    }

    @Override
    public ResponseResult<Boolean> isLikeArticle(Long articleId) {
        if (articleId == null || articleId <= 0)
            return ResponseResult.failure("文章编号参数错误");
        Long userId = securityUtils.getCurrentUserId();
        if (userId == null)
            return ResponseResult.failure("用户未登录");
        Article article = articleMapper.selectById(articleId);
        if (article == null
                || !Integer.valueOf(1).equals(article.getStatus())) {
            throw new BusinessException("文章不存在或不是公开状态");
        }

            QueryWrapper<Like> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("user_id", userId);
            queryWrapper.eq("type_id", articleId);
            queryWrapper.eq("type", 1);
            Like like = likeMapper.selectOne(queryWrapper);
            return ResponseResult.success(like != null);

    }
}
