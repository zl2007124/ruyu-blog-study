package xyz.kuailemao.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("sys_log")
public class OperationLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 模块名称 */
    private String module;

    /** 操作名称 */
    private String operation;

    /** 操作人员 */
    private String userName;

    /** IP地址 */
    private String ip;

    /** 操作地点 */
    private String address;

    /** 0成功 1失败 2异常 */
    private Integer state;

    /** 执行的方法 */
    private String method;

    /** 请求方式 */
    private String reqMapping;

    /** 请求参数 */
    private String reqParameter;

    /** 异常信息 */
    private String exception;

    /** 返回参数 */
    private String returnParameter;

    /** 请求地址 */
    private String reqAddress;

    /** 执行耗时，单位毫秒 */
    private Long time;

    /** 操作描述 */
    private String description;

    private Date createTime;

    private Date updateTime;

    private Integer isDeleted;
}