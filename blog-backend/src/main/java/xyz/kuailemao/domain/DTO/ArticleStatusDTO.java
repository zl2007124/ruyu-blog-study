package xyz.kuailemao.domain.DTO;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class ArticleStatusDTO {

    @NotNull(message = "文章编号不能为空")
    @Positive(message = "文章编号必须大于0")
    private Long id;

    @NotNull(message = "文章状态不能为空")
    @Min(value = 1, message = "文章状态只能是1、2、3")
    @Max(value = 3, message = "文章状态只能是1、2、3")
    private Integer status;
}