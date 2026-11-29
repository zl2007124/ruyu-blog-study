package xyz.kuailemao.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 统一状态码枚举。
 * （框架层代码，直接使用，学习过程中可按需增加）
 */
@Getter
@AllArgsConstructor
public enum RespEnum {

    /** 请求成功 */
    SUCCESS(200, "success"),
    /** 请求失败 */
    FAILURE(500, "failure"),
    /** 用户名或密码错误 */
    USERNAME_OR_PASSWORD_ERROR(1001, "用户名或密码错误"),
    /** 未登录 */
    NOT_LOGIN(1002, "请先登录"),
    /** 没有权限 */
    NO_PERMISSION(1003, "没有权限"),
    /** 请求频繁 */
    REQUEST_FREQUENTLY(1004, "请求频繁"),
    /** 验证码错误 */
    VERIFY_CODE_ERROR(1005, "验证码错误"),
    /** 用户名或邮箱已存在 */
    USERNAME_OR_EMAIL_EXIST(1006, "用户名或邮箱已存在"),
    /** 参数错误 */
    PARAM_ERROR(1007, "参数错误"),
    /** 其他故障 */
    OTHER_ERROR(1008, "其他故障");

    private final Integer code;
    private final String msg;
}
