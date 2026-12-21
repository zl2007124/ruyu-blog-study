package xyz.kuailemao.service;

import xyz.kuailemao.domain.DTO.UserRoleAssignDTO;
import xyz.kuailemao.domain.response.ResponseResult;

import java.util.List;

public interface UserRoleService {

    /**
     * 查询指定用户已绑定的角色编号，用于角色分配页面回显。
     */
    ResponseResult<List<Long>> listUserRoleIds(Long userId);

    /**
     * 将指定用户的角色覆盖保存为提交的最终列表。
     */
    ResponseResult<Void> assignUserRoles(UserRoleAssignDTO dto);
}
