package xyz.kuailemao.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("t_like")
public class Like {

    /** 点赞记录编号 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 点赞用户编号 */
    private Long userId;

    /** 点赞类型：1文章， */
    private Integer type;

    /** 被点赞对象编号；type为1时是文章编号 */
    private Long typeId;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;
}