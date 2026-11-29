package xyz.kuailemao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import xyz.kuailemao.domain.entity.Permission;

import java.util.List;

/**
 * 权限 Mapper。
 *
 * TODO (Day 8)：自定义方法 —— 根据角色 id 查权限列表（多表联查 sys_role_permission + sys_permission）
 */
@Mapper
public interface PermissionMapper extends BaseMapper<Permission> {

    // TODO: List<Permission> selectPermissionsByRoleId(Long roleId)
}
