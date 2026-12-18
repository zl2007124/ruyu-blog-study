package xyz.kuailemao.domain.DTO;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class RoleStatusDTO {

    @NotNull(message = "角色编号不能为空")
    @Positive(message = "角色编号必须为正整数")
    private Long id;

    @NotNull(message = "角色状态不能为空")
    @Min(value = 0, message = "角色状态只能是0或1")
    @Max(value = 1, message = "角色状态只能是0或1")
    private Integer status;
}