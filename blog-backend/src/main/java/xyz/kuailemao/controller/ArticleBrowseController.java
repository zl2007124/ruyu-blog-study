package xyz.kuailemao.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;
import xyz.kuailemao.annotation.AccessLimit;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.ArticleListVO;
import xyz.kuailemao.service.ArticleBrowseService;
import java.util.List;

/** 路径尽量沿用原项目，返回值使用骨架现有ArticleListVO，暂不宣称原前端完全兼容。 */
@RestController
@RequestMapping("/article")
public class ArticleBrowseController {
    @Resource
    private ArticleBrowseService browseService;

    @GetMapping("/hot")
    @AccessLimit(seconds = 60, maxCount = 60)
    public ResponseResult<List<ArticleListVO>> hot(@RequestParam(defaultValue = "5") int limit) {
        return ResponseResult.success(browseService.hot(limit));
    }

    @GetMapping("/recommend")
    public ResponseResult<List<ArticleListVO>> recommend(@RequestParam(defaultValue = "5") int limit) {
        return ResponseResult.success(browseService.recommend(limit));
    }

    @GetMapping("/random")
    public ResponseResult<List<ArticleListVO>> random(@RequestParam(defaultValue = "5") int limit) {
        return ResponseResult.success(browseService.random(limit));
    }

    @GetMapping("/related/{categoryId}/{articleId}")
    public ResponseResult<List<ArticleListVO>> related(@PathVariable Long categoryId,
            @PathVariable Long articleId, @RequestParam(defaultValue = "5") int limit) {
        return ResponseResult.success(browseService.related(categoryId, articleId, limit));
    }

    // 分页归档替代一次返回全部正文的原时间轴，避免大响应。
    @GetMapping("/archive")
    public ResponseResult<Page<ArticleListVO>> archive(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        return ResponseResult.success(browseService.archive(page, pageSize, year, month));
    }
}
