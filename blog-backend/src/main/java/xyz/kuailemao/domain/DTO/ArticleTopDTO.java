package xyz.kuailemao.domain.DTO;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class ArticleTopDTO {

    @NotNull(message = "文章编号不能为空")
    @Positive(message = "文章编号必须大于0")
    private Long id;

    @NotNull(message = "置顶值不能为空")
    @Min(value = 0, message = "置顶值只能是0或1")
    @Max(value = 1, message = "置顶值只能是0或1")
    private Integer isTop;
}