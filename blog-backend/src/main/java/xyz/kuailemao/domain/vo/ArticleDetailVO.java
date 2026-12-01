package xyz.kuailemao.domain.vo;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ArticleDetailVO {
    // 文章编号
    private Long id;

    // 文章标题
    private String articleTitle;

    // 文章封面
    private String articleCover;

    // 分类编号
    private Long categoryId;

    // 分类名称，需要根据分类编号查询
    private String categoryName;

    // 访问量
    private Long visitCount;

    // 发布时间
    private Date createTime;

    // 文章正文
    private String articleContent;

    // 文章类型：1原创、2转载、3翻译
    private Integer articleType;

    // 更新时间
    private Date updateTime;
}
