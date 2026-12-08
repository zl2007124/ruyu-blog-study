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
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_comment")
public class Comment {

    //评论id
    private Long id;
     //1.文章 2.留言板
    private Integer type;
    //type为1时保存文章编号
    private Long typeId;

    private Long parentId;
    private Long replyId;

    private String commentContent;

    private Long commentUserId;
    private Long replyUserId;

    private Integer isCheck;

    private Date createTime;
    private Date updateTime;

    @TableLogic(value = "0", delval= "1")
    private Integer isDeleted;
}
