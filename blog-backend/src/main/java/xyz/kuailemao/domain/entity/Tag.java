package xyz.kuailemao.domain.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 标签实体（对应表 t_tag）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_tag")
public class Tag {

    private Long id;
    /** 标签名 */
    private String tagName;
    private Date createTime;
    @TableLogic(value = "0", delval = "1")
    private Integer isDeleted;
}
