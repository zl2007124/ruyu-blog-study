package xyz.kuailemao.domain.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.baomidou.mybatisplus.annotation.TableName;
import xyz.kuailemao.domain.BaseData;

import java.util.Date;

/**
 * 用户实体（对应表 sys_user）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_user")
public class User implements BaseData {

    private Long id;
    /** 昵称 */
    private String nickname;
    /** 用户名 */
    private String username;
    /** 密码（存 BCrypt 加密后的值） */
    private String password;
    /** 凭证版本，修改密码时递增 */
    private Integer tokenVersion;
    /** 性别 0未定义 1男 2女 */
    private Integer gender;
    /** 头像 */
    private String avatar;
    /** 个人简介 */
    private String intro;
    /** 邮箱 */
    private String email;
    /** 注册方式 0邮箱/账号 1Gitee 2GitHub */
    private Integer registerType;
    /** 登录IP */
    private String loginIp;
    /** 注册IP */
    private String registerIp;
    /** 是否禁用 0否 1是 */
    private Integer isDisable;
    /** 最近登录时间 */
    private Date loginTime;
    private Date createTime;
    private Date updateTime;
    /** 逻辑删除 0未删除 1已删除 */
    private Integer isDeleted;
}
