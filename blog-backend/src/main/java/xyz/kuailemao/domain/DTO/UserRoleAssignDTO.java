package xyz.kuailemao.domain.DTO;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class UserRoleAssignDTO {

    @NotNull(message = "用户编号不能为空")
    @Positive(message = "用户编号必须为正整数")
    private Long userId;

    @NotNull(message = "角色列表不能为空")
    @Size(max = 100, message = "一次最多分配100个角色")
    private List<
            @NotNull(message = "角色编号不能为空")
            @Positive(message = "角色编号必须为正整数")
                    Long> roleIds;
}