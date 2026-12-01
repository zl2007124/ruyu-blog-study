package xyz.kuailemao.domain.DTO;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.List;

@Data
public class ArticleAddDTO {

    @NotBlank(message = "文章标题不能为空")
    @Size(max = 50, message = "文章标题不能超过50个字符")
    private String articleTitle;

    @NotBlank(message = "文章正文不能为空")
    private String articleContent;

    private String articleCover;

    @NotNull(message = "分类编号不能为空")
    @Positive(message = "分类编号必须大于0")
    private Long categoryId;

    @NotNull(message = "文章类型不能为空")
    @Min(value = 1, message = "文章类型不合法")
    @Max(value = 3, message = "文章类型不合法")
    private Integer articleType;

    @NotNull(message = "文章状态不能为空")
    @Min(value = 1, message = "文章状态不合法")
    @Max(value = 3, message = "文章状态不合法")
    private Integer status;

    private List<@NotNull @Positive Long> tagIds;
}