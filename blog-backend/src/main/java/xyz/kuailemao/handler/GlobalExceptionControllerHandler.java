package xyz.kuailemao.handler;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.enums.RespEnum;
import xyz.kuailemao.exceptions.BusinessException;

/**
 * 全局异常处理器。
 * （框架层基础版，已实现业务异常 + 参数校验异常，学习时可扩展其他异常类型）
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionControllerHandler {

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseResult<Void> handleUploadSizeException(MaxUploadSizeExceededException e) {
        return ResponseResult.failure(RespEnum.PARAM_ERROR.getCode(), "图片不能超过5MB，请同时控制请求总大小在6MB以内");
    }

    /**
     * 业务异常
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseResult<Void> handleBusinessException(BusinessException e) {
        log.warn("业务异常，错误码为{}", e.getCode());
        return ResponseResult.failure(e.getCode(), e.getMessage());
    }

    /**
     * 参数校验异常（@Valid 触发）
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseResult<Void> handleValidException(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(err -> err.getDefaultMessage())
                .orElse(RespEnum.PARAM_ERROR.getMsg());
        return ResponseResult.failure(RespEnum.PARAM_ERROR.getCode(), msg);
    }

    /**
     * 兜底异常
     */
    @ExceptionHandler(Exception.class)
    public ResponseResult<Void> handleException(Exception e) {
        // 异常消息和嵌套异常可能包含凭证，仅保留异常类型和出错位置。
        StackTraceElement[] stack = e.getStackTrace();
        String location = stack.length == 0 ? "未知位置" : stack[0].toString();
        log.error("系统异常，类型为{}，位置为{}", e.getClass().getSimpleName(), location);
        return ResponseResult.failure(RespEnum.OTHER_ERROR.getCode(), RespEnum.OTHER_ERROR.getMsg());
    }
}
