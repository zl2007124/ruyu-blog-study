package xyz.kuailemao.domain.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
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
@TableName("t_comment")
public class Comment {

    private Long id;
    private Long articleId;
    private Long userId;
    private Long parentId;
    private Long replyUserId;
    private String commentContent;
    private Date createTime;
    @TableLogic(value = "0", delval= "1")
    private Integer isDeleted;
}
