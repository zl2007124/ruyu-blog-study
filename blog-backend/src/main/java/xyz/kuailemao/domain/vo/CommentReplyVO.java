package xyz.kuailemao.domain.vo;

import lombok.Data;

import java.util.Date;

@Data
public class CommentReplyVO {

    /** 当前回复编号 */
    private Long id;

    /** 所属文章编号 */
    private Long articleId;

    /** 所属顶级评论编号 */
    private Long parentId;

    /** 直接回复的评论编号 */
    private Long replyId;

    /** 当前回复的发表者编号 */
    private Long commentUserId;

    /** 发表者昵称 */
    private String nickname;

    /** 发表者头像 */
    private String avatar;

    /** 被回复用户编号 */
    private Long replyUserId;

    /** 被回复用户昵称 */
    private String replyNickname;

    /** 当前回复正文 */
    private String commentContent;

    /** 创建时间 */
    private Date createTime;
}