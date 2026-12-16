package xyz.kuailemao.controller;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import xyz.kuailemao.annotation.AccessLimit;
import xyz.kuailemao.domain.DTO.CommentAddDTO;
import xyz.kuailemao.domain.DTO.CommentAuditDTO;
import xyz.kuailemao.domain.entity.Comment;
import xyz.kuailemao.domain.response.ResponseResult;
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
    @AccessLimit(seconds=60,maxCount = 30)
    public ResponseResult<Void> audit(
            @RequestBody @Valid CommentAuditDTO dto){
        return commentService.auditComment(dto);
    }
}
