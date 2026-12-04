package xyz.kuailemao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import xyz.kuailemao.domain.entity.Permission;

import java.util.List;

/**
 * 权限 Mapper。
 *
 * TODO (Day 8)：自定义方法 —— 根据角色 id 查权限列表（多表联查 sys_role_permission + sys_permission）
 */
@Mapper
public interface PermissionMapper extends BaseMapper<Permission> {

    @Select("""
        SELECT DISTINCT p.*
        FROM sys_permission p
        JOIN sys_role_permission rp ON p.id = rp.permission_id
        WHERE rp.role_id = #{roleId}
          AND p.is_deleted = 0
        """)
    List<Permission> selectPermissionsByRoleId(
            @Param("roleId") Long roleId);
}
