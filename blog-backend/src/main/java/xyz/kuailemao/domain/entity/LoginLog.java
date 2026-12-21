package xyz.kuailemao.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("sys_login_log")
public class LoginLog {

    /** 日志编号 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 登录用户名 */
    private String userName;

    /** 登录IP */
    private String ip;

    /** 登录地址 */
    private String address;

    /** 浏览器 */
    private String browser;

    /** 操作系统 */
    private String os;

    /** 登录来源 0前台 1后台 2其他 */
    private Integer type;

    /** 登录状态 0成功 1失败 */
    private Integer state;

    /** 登录信息 */
    private String message;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

    /** 是否删除 */
    private Integer isDeleted;
}