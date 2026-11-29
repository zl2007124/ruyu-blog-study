package xyz.kuailemao.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import xyz.kuailemao.domain.BaseData;

import java.util.Date;

/**
 * 文章实体（对应表 t_article）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_article")
public class Article implements BaseData {

    private Long id;
    /** 作者 id */
    private Long userId;
    /** 分类 id */
    private Long categoryId;
    /** 封面图 */
    private String articleCover;
    /** 标题 */
    private String articleTitle;
    /** 内容 */
    private String articleContent;
    /** 类型 1原创 2转载 3翻译 */
    private Integer articleType;
    /** 是否置顶 0否 1是 */
    private Integer isTop;
    /** 状态 1公开 2私密 3草稿 */
    private Integer status;
    /** 访问量 */
    private Long visitCount;
    private Date createTime;
    private Date updateTime;
    // 统计文章数量时，也要排除已经逻辑删除的文章。
    @TableLogic(value = "0", delval = "1")
    private Integer isDeleted;
}
