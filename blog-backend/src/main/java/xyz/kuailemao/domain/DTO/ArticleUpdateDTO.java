package xyz.kuailemao.domain.DTO;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class ArticleUpdateDTO {

    @NotBlank(message = "标题不能为空")
    @Size(max = 50, message = "文章标题不能超过50个字符")
    private String articleTitle;
    @NotBlank(message = "文章正文不能为空")
    private String articleContent;
    @NotNull(message = "id不能为空")
    @Positive(message = "id必须为正数")
    private Long id;

    @NotNull(message = "状态不能为空")
    @Min(value = 1, message = "状态不合法")
    @Max(value = 3, message = "状态不合法")
    private Integer status;

    // 不传表示保留原封面，空字符串表示清除
    private String articleCover;
}
