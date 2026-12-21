package xyz.kuailemao.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import xyz.kuailemao.annotation.AccessLimit;
import xyz.kuailemao.annotation.LogAnnotation;
import xyz.kuailemao.domain.DTO.CommentAddDTO;
import xyz.kuailemao.domain.DTO.CommentAuditDTO;
import xyz.kuailemao.domain.DTO.CommentQueryDTO;
import xyz.kuailemao.domain.entity.Comment;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.CommentBackVO;
import xyz.kuailemao.domain.vo.CommentReplyVO;
import xyz.kuailemao.mapper.CommentMapper;
import xyz.kuailemao.service.CommentService;

/**
 * 评论接口（Day 12 实现）。
 */
@RestController
@RequestMapping("/comment")
public class CommentController {


    @Resource
    private CommentMapper commentMapper;
    @Resource
    private CommentService commentService;
    /**
     * 发表评论
     */
    @PostMapping
    public ResponseResult<Void> add(@RequestBody @Valid CommentAddDTO commentAddDTO) {
        return commentService.addComment(commentAddDTO);
    }

    /** 当前用户删除自己的评论，包括待审核评论。 */
    @DeleteMapping("/own/{id}")
    @AccessLimit(seconds = 60, maxCount = 30)
    public ResponseResult<Void> deleteOwn(@PathVariable("id") Long id) {
        return commentService.deleteOwnComment(id);
    }

    /**
     * 评论列表
     */
    @GetMapping("/list")
    public ResponseResult<?> list(@RequestParam Long articleId,
                                  @RequestParam(defaultValue = "1") Integer page,
                                  @RequestParam(defaultValue = "10") Integer pageSize) {
        return commentService.listComment(articleId, page, pageSize);
    }
    /*
    * 修改评论审核状态*/

    @PostMapping("/back/audit")
    @LogAnnotation(module = "评论管理", operation = "审核评论")
    @AccessLimit(seconds=60,maxCount = 30)
    public ResponseResult<Void> audit(
            @RequestBody @Valid CommentAuditDTO dto){
        return commentService.auditComment(dto);
    }
    /*
    * 后台评论分页查询*/
    @PostMapping("/back/list")
    @AccessLimit(seconds = 60,maxCount = 30)
    public ResponseResult<Page<CommentBackVO>> listBack(@RequestBody @Valid CommentQueryDTO dto){
        return commentService.listBackComment(dto);
    };
    /**
     * 公开查询楼内回复。
     */
    @GetMapping("/reply/list")
    @AccessLimit(seconds = 60, maxCount = 30)
    public ResponseResult<Page<CommentReplyVO>> listReply(
            @RequestParam("articleId") Long articleId,
            @RequestParam("parentId") Long parentId,
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", defaultValue = "10")
            Integer pageSize) {

        return commentService.listReplyComment(
                articleId,
                parentId,
                page,
                pageSize
        );
    }
    /**
     * 后台删除文章评论。
     */
    @DeleteMapping("/back/delete/{id}")
    @LogAnnotation(module = "评论管理", operation = "后台删除评论", idLabel = "评论")
    @AccessLimit(seconds = 60, maxCount = 30)
    public ResponseResult<Void> deleteAsAdmin(
            @PathVariable("id") Long id) {

        return commentService.deleteCommentAsAdmin(id);
    }
}
