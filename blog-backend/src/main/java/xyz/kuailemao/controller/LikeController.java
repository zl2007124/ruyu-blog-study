package xyz.kuailemao.controller;

import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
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
}


