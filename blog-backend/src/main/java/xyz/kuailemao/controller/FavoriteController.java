package xyz.kuailemao.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import xyz.kuailemao.annotation.AccessLimit;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.FavoriteListVO;
import xyz.kuailemao.service.FavoriteService;

@RestController
@RequestMapping("/favorite")
public class FavoriteController {

    @Resource
    private FavoriteService favoriteService;

    /** 分页查询当前登录用户的有效收藏。 */
    @GetMapping("/mine")
    @AccessLimit(seconds = 60, maxCount = 30)
    public ResponseResult<Page<FavoriteListVO>> listMyFavorites(
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        return favoriteService.listMyFavorites(page, pageSize);
    }

    @PostMapping("/article/{articleId}")
    @AccessLimit(seconds = 60, maxCount = 30)
    public ResponseResult<Void> favoriteArticle(@PathVariable("articleId") Long articleId) {
        return favoriteService.favoriteArticle(articleId);
    }

    @DeleteMapping("/article/{articleId}")
    @AccessLimit(seconds = 60, maxCount = 30)
    public ResponseResult<Void> cancelFavoriteArticle(@PathVariable("articleId") Long articleId) {
        return favoriteService.cancelFavoriteArticle(articleId);
    }

    @GetMapping("/article/{articleId}")
    @AccessLimit(seconds = 60, maxCount = 60)
    public ResponseResult<Boolean> isFavoriteArticle(@PathVariable("articleId") Long articleId) {
        return favoriteService.isFavoriteArticle(articleId);
    }
}
