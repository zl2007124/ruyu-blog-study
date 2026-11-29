package xyz.kuailemao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import xyz.kuailemao.domain.entity.Role;

import java.util.List;

/**
 * 角色 Mapper。
 *
 * TODO (Day 8)：自定义方法 —— 根据用户 id 查该用户的角色列表（多表联查 sys_user_role + sys_role）
 */
@Mapper
public interface RoleMapper extends BaseMapper<Role> {

    // TODO: List<Role> selectRolesByUserId(Long userId)
}
