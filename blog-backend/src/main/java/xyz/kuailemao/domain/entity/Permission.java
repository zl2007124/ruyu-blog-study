package xyz.kuailemao.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import xyz.kuailemao.domain.BaseData;

import java.util.Date;

/**
 * 权限实体（对应表 sys_permission）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_permission")
public class Permission implements BaseData {

    private Long id;
    /** 权限描述，如 "新增文章" */
    private String permissionDesc;
    /** 权限标识字符，如 "system:article:add" */
    private String permissionKey;
    /** 关联菜单 id */
    private Long menuId;
    private Date createTime;
    private Date updateTime;
    private Integer isDeleted;
}
