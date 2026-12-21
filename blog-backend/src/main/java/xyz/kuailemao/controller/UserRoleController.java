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
import xyz.kuailemao.domain.DTO.UserRoleAssignDTO;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.service.UserRoleService;

import java.util.List;

@RestController
@RequestMapping("/user/role")
public class UserRoleController {

    @Resource
    private UserRoleService userRoleService;

    /**
     * 查询指定用户已绑定的角色编号。
     */
    @GetMapping("/ids/{userId}")
    @AccessLimit(seconds = 60, maxCount = 30)
    public ResponseResult<List<Long>> listUserRoleIds(@PathVariable("userId") Long userId) {
        return userRoleService.listUserRoleIds(userId);
    }

    /**
     * 覆盖保存用户角色；安全配置同时检查角色新增和移除权限。
     */
    @PostMapping("/assign")
    @LogAnnotation(module = "用户管理", operation = "分配用户角色")
    @AccessLimit(seconds = 60, maxCount = 30)
    public ResponseResult<Void> assignUserRoles(@RequestBody @Valid UserRoleAssignDTO dto) {
        return userRoleService.assignUserRoles(dto);
    }
}
