package xyz.kuailemao.controller;

import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;
import xyz.kuailemao.annotation.AccessLimit;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.service.LikeService;


@RestController
@RequestMapping("/like")
public class LikeController {

    @Resource
    private LikeService likeService;

    @PostMapping("/article/{articleId}")
    @AccessLimit(seconds = 60 , maxCount = 30)
    public ResponseResult<Void> likeArticle(@PathVariable("articleId") Long articleId) {
        return likeService.likeArticle(articleId);
    }
    @DeleteMapping("/article/{articleId}")
    @AccessLimit(seconds = 60, maxCount = 30)
    public ResponseResult<Void> cancelArticleLike(
            @PathVariable("articleId") Long articleId) {

        return likeService.cancelLikeArticle(articleId);
    }
    @GetMapping("/article/{articleId}")
    @AccessLimit(seconds = 60, maxCount = 60)
    public ResponseResult<Boolean> isLikeArticle(@PathVariable("articleId") Long articleId) {
        return likeService.isLikeArticle(articleId);
    }
}


