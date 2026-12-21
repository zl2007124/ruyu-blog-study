package xyz.kuailemao.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import xyz.kuailemao.annotation.AccessLimit;
import xyz.kuailemao.annotation.LogAnnotation;
import xyz.kuailemao.domain.DTO.*;
import xyz.kuailemao.domain.entity.Article;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.ArticleBackVO;
import xyz.kuailemao.domain.vo.ArticleDetailVO;
import xyz.kuailemao.domain.vo.ArticleEditVO;
import xyz.kuailemao.service.ArticleService;

/**
 * 文章接口（Day 3 + Day 11 实现）。
 */
@RestController
@RequestMapping("/article")
public class ArticleController {

    @Resource
    private ArticleService articleService;

    /** 后台文章列表：查询条件与公开列表独立。 */
    @PostMapping("/back/list")
    @AccessLimit(seconds = 60, maxCount = 30)
    public ResponseResult<Page<ArticleBackVO>> listBack(
            @RequestBody @Valid ArticleQueryDTO dto) {
        return articleService.listBackArticle(dto);
    }

    /**
     * 分页查询文章列表
     */
    @AccessLimit(seconds = 10, maxCount = 3,msg = "太快了喵！请稍后再尝试喵！")
    @GetMapping("/list")
    public ResponseResult<?> list(@RequestParam(defaultValue = "1") Integer page,
                                  @RequestParam(defaultValue = "10") Integer pageSize,
                                  @RequestParam(required = false) Long categoryId,
                                  @RequestParam(required = false) String keyword,
                                  @RequestParam(required = false) Long tagId) {
         return articleService.listArticle(page, pageSize, categoryId, keyword, tagId);
    }

    /**
     * 文章详情
     */
    @GetMapping("/{id}")
    public ResponseResult<ArticleDetailVO> detail(@PathVariable Long id) {
        return articleService.getArticleDetail(id);
    }

    /** 后台编辑回显：权限由安全配置检查，作者归属由Service检查。 */
    @GetMapping("/back/edit/{id}")
    @AccessLimit(seconds = 60, maxCount = 30)
    public ResponseResult<ArticleEditVO> getArticleForEdit(
            @PathVariable("id") Long id) {
        return articleService.getArticleForEdit(id);
    }

    /**
     * 新增文章（需登录 + 权限校验）
     */
    @PostMapping
    @LogAnnotation(module = "文章管理", operation = "新增文章")
    public ResponseResult<Void> add(@RequestBody @Valid ArticleAddDTO articleAddDTO) {
       return articleService.addArticle(articleAddDTO);
    }

    /**
     * 修改文章
     */
    @PutMapping
    @LogAnnotation(module = "文章管理", operation = "修改文章")
    public ResponseResult<Void> update(@RequestBody @Valid ArticleUpdateDTO articleUpdateDTO) {
        return articleService.updateArticle(articleUpdateDTO);
    }

    /**
     * 删除文章
     */
    @DeleteMapping("/{id}")
    @LogAnnotation(module = "文章管理", operation = "删除文章", idLabel = "文章")
    public ResponseResult<Void> delete(@PathVariable Long id) {
        return articleService.deleteArticle(id);
    }
  /*
  * 文章置顶*/
    @PostMapping("/back/top")
    @LogAnnotation(module = "文章管理", operation = "修改文章置顶状态")
    @AccessLimit(seconds = 60, maxCount = 30)
    public ResponseResult<Void> updateTop(
            @RequestBody @Valid ArticleTopDTO dto) {

        return articleService.updateArticleTop(dto);
    }
    /*
     * 修改文章状态*/
    @PostMapping("/back/status")
    @LogAnnotation(module = "文章管理", operation = "修改文章状态")
    @AccessLimit(seconds = 60, maxCount = 30)
    public ResponseResult<Void> updateStatus(
            @RequestBody @Valid ArticleStatusDTO dto) {

        return articleService.updateArticleStatus(dto);
    }
}
