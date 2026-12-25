package xyz.kuailemao.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("t_comment_notice")
public class CommentNotice {

    // 通知编号
    @TableId(type = IdType.AUTO)
    private Long id;

    // 评论编号
    private Long commentId;

    // 0待处理 1处理中 2成功 3失败 4跳过
    private Integer status;

    // 重试次数
    private Integer retryCount;

    // 下次重试时间
    private Date nextRetryTime;

    // 创建时间
    private Date createTime;

    // 更新时间
    private Date updateTime;
}