package xyz.kuailemao.domain.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("t_article_tag")
public class ArticleTag {

    private Long id;

    // 哪一篇文章
    private Long articleId;

    // 选择了哪个标签
    private Long tagId;

    private Date createTime;

    @TableLogic(value = "0", delval = "1")
    private Integer isDeleted;
}