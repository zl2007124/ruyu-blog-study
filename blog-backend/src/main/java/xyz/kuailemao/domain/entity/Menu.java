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
    /** 重定向地址 */
    private String redirect;

    /** 是否固定页签 0否 1是 */
    private Integer affix;
    /** 父级菜单 ID，顶级菜单为 NULL，兼容旧数据的 0 */
    private Long parentId;
    /** 路由名称 */
    private String name;

    /** 是否隐藏当前菜单 0否 1是 */
    private Integer hideInMenu;

    /** iframe页面地址 */
    private String url;

    /** 面包屑显示配置 */
    private Integer hideInBreadcrumb;

    /** 是否隐藏子菜单 */
    private Integer hideChildrenInMenu;

    /** 是否缓存页面 0否 1是 */
    private Integer keepAlive;

    /** 外部链接打开方式 */
    private String target;
    /** 排序 */
    private Integer orderNum;
    /** 是否禁用 0否 1是 */
    private Integer isDisable;
    private Date createTime;
    private Date updateTime;
    private Integer isDeleted;
}
