package xyz.kuailemao.domain.vo;

import lombok.Data;

import java.util.Date;

@Data
public class RoleListVO {

    /** 角色编号 */
    private Long id;

    /** 展示名称，例如管理员 */
    private String roleName;

    /** 角色标识，例如ADMIN */
    private String roleKey;

    /** 状态：0正常、1停用 */
    private Integer status;

    /** 排序值，越小越靠前 */
    private Long orderNum;

    /** 角色备注 */
    private String remark;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;
}


