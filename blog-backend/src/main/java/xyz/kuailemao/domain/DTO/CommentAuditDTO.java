package xyz.kuailemao.domain.DTO;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class CommentAuditDTO {

    @NotNull(message = "评论编号不能为空")
    @Positive(message = "评论编号必须为正整数")
    private Long id;

    @NotNull(message = "审核状态不能为空")
    @Min(value = 0, message = "审核状态只能是0或1")
    @Max(value = 1, message = "审核状态只能是0或1")
    private Integer isCheck;
}