package xyz.kuailemao.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import xyz.kuailemao.domain.BaseData;

import java.util.Date;

/**
 * 菜单实体（对应表 sys_menu）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_menu")
public class Menu implements BaseData {

    private Long id;
    /** 菜单标题 */
    private String title;
    /** 图标 */
    private String icon;
    /** 路由地址 */
    private String path;
    /** 组件名 */
    private String component;
    /** 父级菜单 id（0 表示顶级） */
    private Long parentId;
    /** 排序 */
    private Integer orderNum;
    /** 是否禁用 0否 1是 */
    private Integer isDisable;
    private Date createTime;
    private Date updateTime;
    private Integer isDeleted;
}
