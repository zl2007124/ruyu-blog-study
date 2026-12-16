package xyz.kuailemao.service;

import xyz.kuailemao.domain.DTO.CommentAddDTO;
import xyz.kuailemao.domain.DTO.CommentAuditDTO;
import xyz.kuailemao.domain.entity.Comment;
import xyz.kuailemao.domain.response.ResponseResult;

/**
 * 评论服务接口（Day 12 实现：发评论 + 异步邮件通知）。
 */
public interface CommentService {

    /**
     * 发表评论。
     * 关键：评论成功后，通过 RabbitMQ 投递一条消息，异步给作者发邮件通知。
     */
    ResponseResult<Void> addComment(CommentAddDTO commentAddDTO);

    /**
     * 查询某文章的评论列表
     */
    ResponseResult<?> listComment(Long articleId, Integer page, Integer pageSize);


    /*
     * 审核评论
     */

    ResponseResult<Void> auditComment(CommentAuditDTO dto);


}
