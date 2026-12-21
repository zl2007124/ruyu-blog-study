package xyz.kuailemao.domain.DTO;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 后台文章分页查询条件。 */
@Data
public class ArticleQueryDTO {

    @NotNull(message = "页码不能为空")
    @Min(value = 1, message = "页码必须大于等于1")
    private Integer page = 1;

    @NotNull(message = "每页数量不能为空")
    @Min(value = 1, message = "每页数量必须大于等于1")
    @Max(value = 100, message = "每页数量不能超过100")
    private Integer pageSize = 10;

    @Size(max = 50, message = "关键词不能超过50个字符")
    private String keyword;

    @Positive(message = "分类编号必须为正数")
    private Long categoryId;

    @Min(value = 1, message = "文章状态不合法")
    @Max(value = 3, message = "文章状态不合法")
    private Integer status;
}
