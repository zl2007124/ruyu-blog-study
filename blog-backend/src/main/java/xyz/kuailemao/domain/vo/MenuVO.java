package xyz.kuailemao.domain.vo;

import lombok.Data;

@Data
public class MenuVO {

    /** 菜单编号 */
    private Long id;

    /** 菜单标题 */
    private String title;

    /** 菜单图标 */
    private String icon;

    /** 路由地址 */
    private String path;

    /** 页面组件 */
    private String component;

    /** 重定向地址 */
    private String redirect;

    /** 是否固定页签 */
    private Boolean affix;

    /** 父级菜单编号 */
    private Long parentId;

    /** 路由名称 */
    private String name;

    /** 是否隐藏当前菜单 */
    private Boolean hideInMenu;

    /** iframe页面地址 */
    private String url;

    /** 是否缓存页面 */
    private Boolean keepAlive;

    /** 外部链接打开方式 */
    private String target;

    /** 排序 */
    private Integer orderNum;
}