package xyz.kuailemao.domain.vo;

import lombok.Data;
import java.util.List;

@Data
public class ArticleEditVO {

    /** 文章编号 */
    private Long id;

    /** 标题 */
    private String articleTitle;

    /** 正文 */
    private String articleContent;

    /** 分类编号 */
    private Long categoryId;

    /** 类型：1原创、2转载、3翻译 */
    private Integer articleType;

    /** 置顶：0否、1是 */
    private Integer isTop;

    /** 状态：1公开、2私密、3草稿 */
    private Integer status;

    /** 数据库保存的封面值 */
    private String articleCover;

    /** 用于页面预览的封面访问地址 */
    private String articleCoverUrl;

    /** 已选择的标签编号 */
    private List<Long> tagIds;
}