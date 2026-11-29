package xyz.kuailemao.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import xyz.kuailemao.domain.BaseData;

import java.util.Date;

/**
 * 角色实体（对应表 sys_role）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_role")
public class Role implements BaseData {

    private Long id;
    /** 角色名称，如 "管理员" */
    private String roleName;
    /** 角色标识字符，如 "admin" */
    private String roleKey;
    /** 状态 0正常 1停用 */
    private Integer status;
    /** 顺序 */
    private Long orderNum;
    /** 备注 */
    private String remark;
    private Date createTime;
    private Date updateTime;
    private Integer isDeleted;
}
