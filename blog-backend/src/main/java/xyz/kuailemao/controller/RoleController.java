package xyz.kuailemao.controller;


import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import xyz.kuailemao.annotation.AccessLimit;
import xyz.kuailemao.annotation.LogAnnotation;
import xyz.kuailemao.domain.DTO.RoleStatusDTO;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.RoleListVO;
import xyz.kuailemao.service.RoleService;

import java.util.List;

@RestController
@RequestMapping("/role")

public class RoleController {

    @Resource
    private RoleService roleService;

    /**
     * 查询全部未删除角色，包含停用角色。
     */
    @GetMapping("/list")
    @AccessLimit(seconds = 60, maxCount = 30)
    public ResponseResult<List<RoleListVO>> listRoles() {
        return roleService.listRoles();
    }

    /**
     * 修改角色状态：0启用、1停用。
     */
    @PostMapping("/update/status")
    @AccessLimit(seconds = 60, maxCount = 30)
    @LogAnnotation(module = "角色管理", operation = "修改角色状态")
    public ResponseResult<Void> updateRoleStatus(@RequestBody @Valid RoleStatusDTO dto) {
        return roleService.updateRoleStatus(dto);
    }
}
