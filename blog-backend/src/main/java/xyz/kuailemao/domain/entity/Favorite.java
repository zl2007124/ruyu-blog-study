package xyz.kuailemao.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("t_favorite")
public class Favorite {

    /** 收藏记录编号 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 收藏用户编号 */
    private Long userId;

    /** 收藏类型：1文章 */
    private Integer type;

    /** 被收藏对象编号；type为1时是文章编号 */
    private Long typeId;

    /** 是否有效：0未收藏、1已收藏 */
    private Integer isCheck;

    /** 收藏时间 */
    private Date createTime;

    /** 是否删除：0未删除、1已删除 */
    private Integer isDeleted;
}