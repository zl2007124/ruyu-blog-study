package xyz.kuailemao.exceptions;

import lombok.Getter;
import xyz.kuailemao.enums.RespEnum;

/**
 * 业务异常。
 * 业务代码里主动 throw new BusinessException(...)，由全局异常处理器统一捕获返回。
 * （框架层代码，直接使用即可）
 */
@Getter
public class BusinessException extends RuntimeException {

    private final Integer code;

    public BusinessException(Integer code, String message) {
        super(message);
        this.code = code;
    }

    public BusinessException(RespEnum respEnum) {
        super(respEnum.getMsg());
        this.code = respEnum.getCode();
    }

    public BusinessException(String message) {
        super(message);
        this.code = RespEnum.FAILURE.getCode();
    }
}
