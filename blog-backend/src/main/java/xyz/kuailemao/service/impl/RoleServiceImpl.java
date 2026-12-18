package xyz.kuailemao.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import xyz.kuailemao.domain.DTO.RoleStatusDTO;
import xyz.kuailemao.domain.entity.Role;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.RoleListVO;
import xyz.kuailemao.mapper.RoleMapper;
import xyz.kuailemao.service.RoleService;
import xyz.kuailemao.utils.SecurityUtils;

import java.util.Date;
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

    @Override
    public ResponseResult<Void> updateRoleStatus(RoleStatusDTO dto) {
        Long userId = securityUtils.getCurrentUserId();
       if(userId == null)
       {
           return ResponseResult.failure("用户未登录");
       }

        if(dto==null||dto.getStatus()==null||dto.getId()==null)
            return ResponseResult.failure("参数为空");
        if (dto.getId() <= 0) {
            return ResponseResult.failure("角色编号必须为正整数");
        }
        Integer targetStatus = dto.getStatus();
        if(!Integer.valueOf(1).equals(targetStatus)&&!Integer.valueOf(0).equals(targetStatus))
           return ResponseResult.failure("状态参数错误");
        QueryWrapper<Role> condition = new QueryWrapper<>();
        condition.eq("id", dto.getId());
        condition.eq("is_deleted", 0);
       Role role = roleMapper.selectOne(condition);
        if(role==null)
            return ResponseResult.failure("角色不存在");
        Integer oldStatus = role.getStatus();
        if (!Integer.valueOf(0).equals(oldStatus)
                && !Integer.valueOf(1).equals(oldStatus)) {
            return ResponseResult.failure("角色原状态异常");
        }
       if(Integer.valueOf(1).equals(targetStatus)&&"ADMIN".equalsIgnoreCase(role.getRoleKey()))
           return ResponseResult.failure("系统管理角色不允许停用");
       if(dto.getStatus().equals(oldStatus))
           return ResponseResult.success();
        UpdateWrapper<Role> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", dto.getId());
        updateWrapper.eq("is_deleted", 0);
        updateWrapper.eq("status", oldStatus);
        updateWrapper.set("status", dto.getStatus());
        updateWrapper.set("update_time", new Date());
        if (Integer.valueOf(1).equals(targetStatus)) {
            updateWrapper.ne("role_key", "ADMIN");
        }
        int rows = roleMapper.update(null, updateWrapper);
        if(rows!=1)
            return ResponseResult.failure("角色状态更新未生效，请刷新后重试");

        return ResponseResult.success();
    }
}
