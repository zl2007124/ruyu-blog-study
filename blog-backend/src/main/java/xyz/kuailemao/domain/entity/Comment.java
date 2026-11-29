package xyz.kuailemao.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 评论实体（对应表 t_comment）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_comment")
public class Comment {

    private Long id;
    /** 文章 id */
    private Long articleId;
    /** 评论人用户 id */
    private Long userId;
    /** 父评论 id（0 表示顶级评论） */
    private Long parentId;
    /** 被回复用户 id */
    private Long replyUserId;
    /** 评论内容 */
    private String commentContent;
    private Date createTime;
    private Integer isDeleted;
}
