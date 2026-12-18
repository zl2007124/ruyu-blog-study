package xyz.kuailemao.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import xyz.kuailemao.domain.entity.Role;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.RoleListVO;
import xyz.kuailemao.mapper.RoleMapper;
import xyz.kuailemao.service.RoleService;
import xyz.kuailemao.utils.SecurityUtils;

import java.util.List;


@Service
public class RoleServiceImpl implements RoleService {

    @Resource
    private SecurityUtils securityUtils;

    @Resource
    private RoleMapper roleMapper;

    @Override
    public ResponseResult<List<RoleListVO>> listRoles() {
       Long userId = securityUtils.getCurrentUserId();
       if(userId == null)
       {
           return ResponseResult.failure("用户未登录");
       }
       QueryWrapper<Role> queryWrapper = new QueryWrapper<>();
       queryWrapper.eq("is_deleted", 0);
       queryWrapper.orderByAsc("order_num");
       queryWrapper.orderByAsc("id");
       List<Role> roleList = roleMapper.selectList(queryWrapper);
       if(roleList==null)
       {
           return ResponseResult.failure("查询角色列表失败");
       }
       List<RoleListVO> roleListVOs = roleList.stream().map(role -> {
           RoleListVO roleListVO = new RoleListVO();
           roleListVO.setId(role.getId());
           roleListVO.setRoleName(role.getRoleName());
           roleListVO.setRoleKey(role.getRoleKey());
           roleListVO.setStatus(role.getStatus());
           roleListVO.setOrderNum(role.getOrderNum());
           roleListVO.setRemark(role.getRemark());
           roleListVO.setCreateTime(role.getCreateTime());
           roleListVO.setUpdateTime(role.getUpdateTime());
           return roleListVO;
       }).toList();
       return ResponseResult.success(roleListVOs);
    }
}
