package xyz.kuailemao.service;

import xyz.kuailemao.domain.DTO.RoleStatusDTO;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.RoleListVO;

import java.util.List;

public interface RoleService {

    /**
     * 查询全部未删除角色，包含停用角色。
     */
    ResponseResult<List<RoleListVO>> listRoles();

    /**
     * 修改角色状态：0启用、1停用。
     */
    ResponseResult<Void> updateRoleStatus(RoleStatusDTO dto);
}
