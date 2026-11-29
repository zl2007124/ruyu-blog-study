package xyz.kuailemao.controller;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import xyz.kuailemao.domain.entity.Article;
import xyz.kuailemao.domain.response.ResponseResult;

/**
 * 文章接口（Day 3 + Day 11 实现）。
 */
@RestController
@RequestMapping("/article")
public class ArticleController {

    /**
     * 分页查询文章列表
     */
    @GetMapping("/list")
    public ResponseResult<?> list(@RequestParam(defaultValue = "1") Integer page,
                                  @RequestParam(defaultValue = "10") Integer pageSize,
                                  @RequestParam(required = false) Long categoryId,
                                  @RequestParam(required = false) String keyword) {
        // TODO: Day 3 实现
        throw new UnsupportedOperationException("TODO: Day 3 实现 list 接口");
    }

    /**
     * 文章详情
     */
    @GetMapping("/{id}")
    public ResponseResult<Article> detail(@PathVariable Long id) {
        // TODO: Day 11 实现（走缓存）
        throw new UnsupportedOperationException("TODO: Day 11 实现 detail 接口");
    }

    /**
     * 新增文章（需登录 + 权限校验）
     */
    @PostMapping
    public ResponseResult<Void> add(@RequestBody Article article) {
        // TODO: Day 3 实现，Day 8 加权限校验（@PreAuthorize）
        throw new UnsupportedOperationException("TODO: 实现 add 接口");
    }

    /**
     * 修改文章
     */
    @PutMapping
    public ResponseResult<Void> update(@RequestBody Article article) {
        // TODO: 实现 update 接口
        throw new UnsupportedOperationException("TODO: 实现 update 接口");
    }

    /**
     * 删除文章
     */
    @DeleteMapping("/{id}")
    public ResponseResult<Void> delete(@PathVariable Long id) {
        // TODO: 实现 delete 接口
        throw new UnsupportedOperationException("TODO: 实现 delete 接口");
    }
}
