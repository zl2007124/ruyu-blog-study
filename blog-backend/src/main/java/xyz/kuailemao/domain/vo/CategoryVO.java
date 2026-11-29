package xyz.kuailemao.domain.vo;


import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

@Data
@Schema(name= "CategoryVO" , description = "分类VO")
public class CategoryVO {
    //分类id
    @Schema(description = "分类id")
    private Long id;
    //分类名称
    @Schema(description = "分类名")
    private String categoryName;
    //分类下文章数量
    @Schema(description = "分类下文章数量")
    private Long articleCount;
    //分类创建时间：与 Category 实体使用相同的 java.util.Date 类型
    private Date createTime;
    //分类更新时间：字段名为 updateTime，@Data 会生成 setUpdateTime 方法
    private Date updateTime;
}
