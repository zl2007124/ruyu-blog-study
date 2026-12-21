package xyz.kuailemao.domain.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("sys_role_menu")
public class RoleMenu {

    @TableId(type= IdType.AUTO)
    private Integer id;

    private Long roleId;

    private Long menuId;

    private Integer isDeleted;
}
