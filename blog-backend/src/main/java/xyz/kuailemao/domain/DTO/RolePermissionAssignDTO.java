package xyz.kuailemao.domain.DTO;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class RolePermissionAssignDTO {

    @NotNull(message = "角色编号不能为空")
    @Positive(message = "角色编号必须为正整数")
    private Long roleId;

    // 空列表表示清空普通角色权限，null表示漏传，不能当作清空。
    @NotNull(message = "权限列表不能为空")
    @Size(max = 500, message = "一次最多分配500个权限")
    private List<
            @NotNull(message = "权限编号不能为空")
            @Positive(message = "权限编号必须为正整数")
            Long> permissionIds;
}
