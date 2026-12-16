package xyz.kuailemao.domain.DTO;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CommentQueryDTO {

    @NotNull(message = "页码不能为空")
    @Min(value = 1, message = "页码必须大于等于1")
    private Integer page = 1;

    @NotNull(message = "每页数量不能为空")
    @Min(value = 1, message = "每页数量必须大于等于1")
    @Max(value = 100, message = "每页数量不能超过100")
    private Integer pageSize = 10;

    @Positive(message = "文章编号必须为正整数")
    private Long articleId;

    @Min(value = 0, message = "审核状态只能是0或1")
    @Max(value = 1, message = "审核状态只能是0或1")
    private Integer isCheck;

    @Size(max = 50, message = "关键词不能超过50个字符")
    private String keyword;
}