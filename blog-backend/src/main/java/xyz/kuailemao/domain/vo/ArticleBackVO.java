package xyz.kuailemao.domain.vo;

import lombok.Data;
import java.util.Date;

@Data
public class ArticleBackVO {

    /** 文章编号 */
    private Long id;

    /** 作者编号 */
    private Long userId;

    /** 文章标题 */
    private String articleTitle;

    /** 封面的访问地址 */
    private String articleCover;

    /** 分类编号 */
    private Long categoryId;

    /** 分类名称 */
    private String categoryName;

    /** 类型：1原创、2转载、3翻译 */
    private Integer articleType;

    /** 置顶：0否、1是 */
    private Integer isTop;

    /** 状态：1公开、2私密、3草稿 */
    private Integer status;

    /** 浏览量 */
    private Long visitCount;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;
}