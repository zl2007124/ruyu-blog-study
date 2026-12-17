package xyz.kuailemao.domain.vo;

import lombok.Data;

import java.util.Date;

@Data
public class FavoriteListVO {

    /** 收藏记录编号 */
    private Long id;

    /** 文章编号，用于阅读或取消收藏 */
    private Long articleId;

    /** 公开文章标题；不可用时使用固定提示 */
    private String articleTitle;

    /** 公开文章封面的访问地址 */
    private String articleCover;

    /** 收藏时间 */
    private Date favoriteTime;

    /** 文章当前是否可以公开查看 */
    private Boolean available;
}