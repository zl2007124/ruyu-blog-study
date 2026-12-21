package xyz.kuailemao.controller;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import xyz.kuailemao.annotation.AccessLimit;
import xyz.kuailemao.annotation.LogAnnotation;
import xyz.kuailemao.domain.DTO.RolePermissionAssignDTO;
import xyz.kuailemao.domain.entity.Permission;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.service.RolePermissionService;

import java.util.List;

@RestController
@RequestMapping("/role/permission")
public class RolePermissionController {

    @Resource
    private RolePermissionService rolePermissionService;

    @GetMapping("/list")
    @AccessLimit(seconds = 60, maxCount = 30)
    public ResponseResult<List<Permission>> listPermissions() {
        return rolePermissionService.listPermissions();
    }

    @GetMapping("/ids/{roleId}")
    @AccessLimit(seconds = 60, maxCount = 30)
    public ResponseResult<List<Long>> listRolePermissionIds(@PathVariable("roleId") Long roleId) {
        return rolePermissionService.listRolePermissionIds(roleId);
    }

    @PostMapping("/assign")
    @LogAnnotation(module = "权限管理", operation = "分配角色权限")
    @AccessLimit(seconds = 60, maxCount = 30)
    public ResponseResult<Void> assignRolePermissions(@RequestBody @Valid RolePermissionAssignDTO dto) {
        return rolePermissionService.assignRolePermissions(dto);
    }
}
