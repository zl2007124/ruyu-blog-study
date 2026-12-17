package xyz.kuailemao.service;

import xyz.kuailemao.domain.response.ResponseResult;

public interface LikeService {

    /**
     * 当前用户点赞公开文章，重复点赞返回成功。
     */
    ResponseResult<Void> likeArticle(Long articleId);
}
