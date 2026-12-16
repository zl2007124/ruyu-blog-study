package xyz.kuailemao.domain.vo;

import lombok.Data;

import java.util.Date;

@Data
public class CommentBackVO {

    /** 评论编号，用于审核和删除 */
    private Long id;

    /** 所属文章编号 */
    private Long articleId;

    /** 所属文章标题 */
    private String articleTitle;

    /** 所属顶级评论编号；顶级评论自身为null */
    private Long parentId;

    /** 直接回复的评论编号 */
    private Long replyId;

    /** 评论发表者编号 */
    private Long commentUserId;

    /** 评论发表者昵称 */
    private String nickname;

    /** 被回复用户编号 */
    private Long replyUserId;

    /** 被回复用户昵称 */
    private String replyNickname;

    /** 评论正文 */
    private String commentContent;

    /** 审核状态：0待审核、1通过 */
    private Integer isCheck;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;
}