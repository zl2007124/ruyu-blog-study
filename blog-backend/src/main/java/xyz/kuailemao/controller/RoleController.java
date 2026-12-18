package xyz.kuailemao.controller;


import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import xyz.kuailemao.annotation.AccessLimit;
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
}
