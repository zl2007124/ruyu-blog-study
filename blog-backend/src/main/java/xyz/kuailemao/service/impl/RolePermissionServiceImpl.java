package xyz.kuailemao.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import xyz.kuailemao.domain.DTO.RolePermissionAssignDTO;
import xyz.kuailemao.domain.entity.Permission;
import xyz.kuailemao.domain.entity.Role;
import xyz.kuailemao.domain.entity.RolePermission;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.exceptions.BusinessException;
import xyz.kuailemao.mapper.PermissionMapper;
import xyz.kuailemao.mapper.RoleMapper;
import xyz.kuailemao.mapper.RolePermissionMapper;
import xyz.kuailemao.service.RolePermissionService;
import xyz.kuailemao.utils.SecurityUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 角色权限查询和覆盖保存。
 */
@Service
public class RolePermissionServiceImpl implements RolePermissionService {

    @Resource
    private SecurityUtils securityUtils;

    @Resource
    private RoleMapper roleMapper;

    @Resource
    private PermissionMapper permissionMapper;

    @Resource
    private RolePermissionMapper rolePermissionMapper;

    @Override
    public ResponseResult<List<Permission>> listPermissions() {
        Long userId = securityUtils.getCurrentUserId();
        if(userId == null)
            return ResponseResult.failure("用户未登录");
        QueryWrapper<Permission> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("is_deleted", 0);
        queryWrapper.orderByAsc("id");
        return ResponseResult.success(permissionMapper.selectList(queryWrapper));
    }

    @Override
    public ResponseResult<List<Long>> listRolePermissionIds(Long roleId) {
        Long userId = securityUtils.getCurrentUserId();
        if(userId == null)
            return ResponseResult.failure("用户未登录");
        if(roleId == null||roleId<=0)
            return ResponseResult.failure("角色编号不能为空");
        QueryWrapper<Role> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("id", roleId);
        queryWrapper.eq("is_deleted", 0);
        queryWrapper.select("id");

        Role role = roleMapper.selectOne(queryWrapper);

        if (role == null) {
            return ResponseResult.failure("角色不存在");
        }
        QueryWrapper<RolePermission> queryWrapper2 = new QueryWrapper<>();
        queryWrapper2.select("permission_id");
        queryWrapper2.eq("role_id", roleId);
        queryWrapper2.orderByAsc("permission_id");
        List<RolePermission> permissionIds = rolePermissionMapper.selectList(queryWrapper2);
        List<Long> permissionIdsList = new ArrayList<>();

        for (RolePermission permissionId : permissionIds) {
            permissionIdsList.add(permissionId.getPermissionId());
        }
        return ResponseResult.success(permissionIdsList);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResponseResult<Void> assignRolePermissions(RolePermissionAssignDTO dto) {
        // 1. 检查操作人登录，以及目标角色、权限编号列表。
        Long operatorId = securityUtils.getCurrentUserId();
        if (operatorId == null) {
            throw new BusinessException("请先登录");
        }
        if (dto == null
                || dto.getRoleId() == null
                || dto.getRoleId() <= 0
                || dto.getPermissionIds() == null
                || dto.getPermissionIds().size() > 500) {
            throw new BusinessException("权限分配参数错误");
        }
        for (Long permissionId : dto.getPermissionIds()) {
            if (permissionId == null || permissionId <= 0) {
                throw new BusinessException("权限编号必须为正整数");
            }
        }

        // 2. 锁定目标角色，让经过本方法修改同一角色的请求依次执行。
        // role_key用于ADMIN保护，不能只查id。
        QueryWrapper<Role> roleQuery = new QueryWrapper<>();
        roleQuery.select("id", "role_key");
        roleQuery.eq("id", dto.getRoleId());
        roleQuery.eq("is_deleted", 0);
        roleQuery.last("FOR UPDATE");
        Role role = roleMapper.selectOne(roleQuery);
        if (role == null) {
            throw new BusinessException("角色不存在");
        }
        if ("ADMIN".equalsIgnoreCase(role.getRoleKey())) {
            throw new BusinessException("不允许修改系统管理员角色的权限");
        }

        // 3. 数量不一致表示提交编号重复，或包含不存在、已删除的权限。
        // 空列表表示清空普通角色权限，跳过空IN查询。
        if (!dto.getPermissionIds().isEmpty()) {
            QueryWrapper<Permission> permissionQuery = new QueryWrapper<>();
            permissionQuery.in("id", dto.getPermissionIds());
            permissionQuery.eq("is_deleted", 0);
            long permissionCount = permissionMapper.selectCount(permissionQuery);
            if (permissionCount != dto.getPermissionIds().size()) {
                throw new BusinessException("权限编号重复，或权限不存在、已删除");
            }
        }

        // 4. 删除目标角色的全部旧关联；原本没有权限时删除0行也正常。
        QueryWrapper<RolePermission> deleteQuery = new QueryWrapper<>();
        deleteQuery.eq("role_id", dto.getRoleId());
        rolePermissionMapper.delete(deleteQuery);

        // 5. 直接保存提交的最终权限列表，失败抛异常，由事务恢复旧关联。
        for (Long permissionId : dto.getPermissionIds()) {
            RolePermission relation = new RolePermission();
            relation.setRoleId(dto.getRoleId());
            relation.setPermissionId(permissionId);
            int rows = rolePermissionMapper.insert(relation);
            if (rows != 1) {
                throw new BusinessException("保存角色权限失败");
            }
        }
        return ResponseResult.success();
    }
}
