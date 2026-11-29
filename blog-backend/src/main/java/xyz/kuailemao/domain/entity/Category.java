package xyz.kuailemao.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 分类实体（对应表 t_category）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_category")
public class Category {

    private Long id;
    /** 分类名 */
    private String categoryName;
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

    // 0 为未删除、1 为已删除；普通查询自动排除已删除记录。
    @TableLogic(value = "0", delval = "1")
    private Integer isDeleted;
}
