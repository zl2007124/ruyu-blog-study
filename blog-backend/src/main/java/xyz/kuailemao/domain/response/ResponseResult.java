package xyz.kuailemao.domain.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import xyz.kuailemao.enums.RespEnum;

/**
 * 统一响应体。
 * 所有接口统一返回 { code, msg, data } 结构，方便前端统一处理。
 * （框架层代码，直接使用即可）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ResponseResult<T> {

    /** 状态码 */
    private Integer code;

    /** 提示信息 */
    private String msg;

    /** 返回数据 */
    private T data;

    public static <T> ResponseResult<T> success() {
        return new ResponseResult<>(RespEnum.SUCCESS.getCode(), RespEnum.SUCCESS.getMsg(), null);
    }

    public static <T> ResponseResult<T> success(T data) {
        return new ResponseResult<>(RespEnum.SUCCESS.getCode(), RespEnum.SUCCESS.getMsg(), data);
    }

    public static <T> ResponseResult<T> success(T data, String msg) {
        return new ResponseResult<>(RespEnum.SUCCESS.getCode(), msg, data);
    }

    public static <T> ResponseResult<T> failure(Integer code, String msg) {
        return new ResponseResult<>(code, msg, null);
    }

    public static <T> ResponseResult<T> failure() {
        return new ResponseResult<>(RespEnum.FAILURE.getCode(), RespEnum.FAILURE.getMsg(), null);
    }

    public static <T> ResponseResult<T> failure(String msg) {
        return new ResponseResult<>(RespEnum.FAILURE.getCode(), msg, null);
    }
}
