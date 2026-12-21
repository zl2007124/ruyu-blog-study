package xyz.kuailemao.service;

import xyz.kuailemao.domain.DTO.RolePermissionAssignDTO;
import xyz.kuailemao.domain.entity.Permission;
import xyz.kuailemao.domain.response.ResponseResult;

import java.util.List;

public interface RolePermissionService {

    /**
     * 查询未删除的可选权限，供分配页面展示。
     */
    ResponseResult<List<Permission>> listPermissions();

    /**
     * 查询指定角色已绑定的权限编号，供分配页面回显。
     */
    ResponseResult<List<Long>> listRolePermissionIds(Long roleId);

    /**
     * 将指定角色的权限覆盖保存为提交的最终列表。
     */
    ResponseResult<Void> assignRolePermissions(RolePermissionAssignDTO dto);
}
