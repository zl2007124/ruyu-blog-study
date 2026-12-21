package xyz.kuailemao.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import xyz.kuailemao.domain.DTO.UserRoleAssignDTO;
import xyz.kuailemao.domain.entity.Role;
import xyz.kuailemao.domain.entity.User;
import xyz.kuailemao.domain.entity.UserRole;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.exceptions.BusinessException;
import xyz.kuailemao.mapper.RoleMapper;
import xyz.kuailemao.mapper.UserMapper;
import xyz.kuailemao.mapper.UserRoleMapper;
import xyz.kuailemao.service.UserRoleService;
import xyz.kuailemao.utils.SecurityUtils;

import java.util.ArrayList;
import java.util.List;

@Service
public class UserRoleServiceImpl implements UserRoleService {

    @Resource
    private SecurityUtils securityUtils;

    @Resource
    private UserMapper userMapper;

    @Resource
    private RoleMapper roleMapper;

    @Resource
    private UserRoleMapper userRoleMapper;

    @Override
    public ResponseResult<List<Long>> listUserRoleIds(Long userId) {
        if (securityUtils.getCurrentUserId() == null) {
            throw new BusinessException("请先登录");
        }
        if (userId == null || userId <= 0) {
            throw new BusinessException("用户编号必须为正整数");
        }

        // 管理员可以查看禁用用户的绑定；已删除或不存在的用户不返回。
        QueryWrapper<User> userQuery = new QueryWrapper<>();
        userQuery.select("id");
        userQuery.eq("id", userId);
        userQuery.eq("is_deleted", 0);
        User targetUser = userMapper.selectOne(userQuery);
        if (targetUser == null) {
            throw new BusinessException("目标用户不存在");
        }

        // 只读取关联表中的绑定编号，不按角色启停重新计算有效权限。
        QueryWrapper<UserRole> relationQuery = new QueryWrapper<>();
        relationQuery.select("role_id");
        relationQuery.eq("user_id", userId);
        relationQuery.orderByAsc("role_id");
        List<UserRole> relations = userRoleMapper.selectList(relationQuery);

        // 查询结果是关联对象列表，接口只需要其中的角色编号。
        List<Long> roleIds = new ArrayList<>();
        for (UserRole relation : relations) {
            roleIds.add(relation.getRoleId());
        }
        return ResponseResult.success(roleIds);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResponseResult<Void> assignUserRoles(UserRoleAssignDTO dto) {
        // 1. operatorId是操作人，dto.userId是被分配角色的目标用户。
        Long operatorId = securityUtils.getCurrentUserId();
        if (operatorId == null) {
            throw new BusinessException("请先登录");
        }

        if (dto == null
                || dto.getUserId() == null
                || dto.getUserId() <= 0
                || dto.getRoleIds() == null
                || dto.getRoleIds().size() > 100) {
            throw new BusinessException("角色分配参数错误");
        }
        for (Long roleId : dto.getRoleIds()) {
            if (roleId == null || roleId <= 0) {
                throw new BusinessException("角色编号必须为正整数");
            }
        }

        // 2. 锁定目标用户，让经过本方法修改同一用户的请求依次执行。
        QueryWrapper<User> userQuery = new QueryWrapper<>();
        userQuery.select("id", "is_disable");
        userQuery.eq("id", dto.getUserId());
        userQuery.eq("is_deleted", 0);
        userQuery.last("FOR UPDATE");
        User targetUser = userMapper.selectOne(userQuery);
        if (targetUser == null) {
            throw new BusinessException("目标用户不存在");
        }
        if (!Integer.valueOf(0).equals(targetUser.getIsDisable())) {
            throw new BusinessException("目标用户已禁用");
        }

        // 3. IN查询不会重复计算同一角色，数量不一致表示有重复或无效编号。
        // 空列表表示清空角色，不执行空IN查询。
        if (!dto.getRoleIds().isEmpty()) {
            QueryWrapper<Role> roleQuery = new QueryWrapper<>();
            roleQuery.in("id", dto.getRoleIds());
            roleQuery.eq("is_deleted", 0);
            long roleCount = roleMapper.selectCount(roleQuery);
            if (roleCount != dto.getRoleIds().size()) {
                throw new BusinessException("角色编号重复，或角色不存在、已删除");
            }
        }

        // 4. 读取旧关联，只检查是否取消了原有ADMIN绑定，不计算差异。
        QueryWrapper<UserRole> relationQuery = new QueryWrapper<>();
        relationQuery.eq("user_id", dto.getUserId());
        List<UserRole> oldRelations = userRoleMapper.selectList(relationQuery);
        for (UserRole relation : oldRelations) {
            Role oldRole = roleMapper.selectById(relation.getRoleId());
            if (oldRole != null
                    && "ADMIN".equalsIgnoreCase(oldRole.getRoleKey())
                    && !dto.getRoleIds().contains(relation.getRoleId())) {
                throw new BusinessException("不允许移除已有的系统管理员角色");
            }
        }

        // 5. 全部检查通过后，删除旧关联、插入提交的新关联。
        // 删除0行正常；插入失败抛异常，由事务恢复原来的关联。
        QueryWrapper<UserRole> deleteQuery = new QueryWrapper<>();
        deleteQuery.eq("user_id", dto.getUserId());
        userRoleMapper.delete(deleteQuery);

        for (Long roleId : dto.getRoleIds()) {
            UserRole relation = new UserRole();
            relation.setUserId(dto.getUserId());
            relation.setRoleId(roleId);
            int rows = userRoleMapper.insert(relation);
            if (rows != 1) {
                throw new BusinessException("保存用户角色失败");
            }
        }
        return ResponseResult.success();
    }
}
