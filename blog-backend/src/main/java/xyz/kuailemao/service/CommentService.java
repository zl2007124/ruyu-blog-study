package xyz.kuailemao.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import xyz.kuailemao.domain.DTO.CommentAddDTO;
import xyz.kuailemao.domain.DTO.CommentAuditDTO;
import xyz.kuailemao.domain.DTO.CommentQueryDTO;
import xyz.kuailemao.domain.entity.Comment;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.CommentBackVO;
import xyz.kuailemao.domain.vo.CommentReplyVO;

/**
 * 评论服务接口（Day 12 实现：发评论 + 异步邮件通知）。
 */
public interface CommentService {

    /**
     * 发表评论。
     * 关键：评论成功后，通过 RabbitMQ 投递一条消息，异步给作者发邮件通知。
     */
    ResponseResult<Void> addComment(CommentAddDTO commentAddDTO);

    /** 当前用户逻辑删除自己发表的文章评论。 */
    ResponseResult<Void> deleteOwnComment(Long id);

    /**
     * 查询某文章的评论列表
     */
    ResponseResult<?> listComment(Long articleId, Integer page, Integer pageSize);

    /**
     * 公开查询某个顶级评论下的回复分页。
     */
    ResponseResult<Page<CommentReplyVO>> listReplyComment(
            Long articleId,
            Long parentId,
            Integer page,
            Integer pageSize);
    /*
     * 审核评论
     */

    ResponseResult<Void> auditComment(CommentAuditDTO dto);
    /**
     * 后台评论分页查询。
     */
    ResponseResult<Page<CommentBackVO>> listBackComment(CommentQueryDTO dto);

    /*
    * 后台管理员逻辑删除文章评论*/
    ResponseResult<Void> deleteCommentAsAdmin(Long id);
}
