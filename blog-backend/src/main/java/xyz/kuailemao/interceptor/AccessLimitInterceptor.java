package xyz.kuailemao.interceptor;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import xyz.kuailemao.annotation.AccessLimit;
import xyz.kuailemao.enums.RespEnum;
import xyz.kuailemao.exceptions.BusinessException;
import xyz.kuailemao.utils.RedisCache;
import xyz.kuailemao.utils.SecurityUtils;

@Component
public class AccessLimitInterceptor implements HandlerInterceptor {

    @Resource
    private RedisCache redisCache;

    @Resource
    private SecurityUtils securityUtils;

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler) {

        // 1. 不是 Controller 方法，就继续处理
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }

        HandlerMethod handlerMethod = (HandlerMethod) handler;

        // 2. 获取方法上的限流注解
        AccessLimit limit =
                handlerMethod.getMethodAnnotation(AccessLimit.class);

        // 没有注解，就不进行这项限流
        if (limit == null) {
            return true;
        }

        // 3. 确定访问者
        Long userId = securityUtils.getCurrentUserId();

        String visitor;

        if (userId != null) {
            visitor = "user:" + userId;
        } else {
            visitor = "ip:" + request.getRemoteAddr();
        }

        // 4. 用 Controller 方法标识接口
        String endpoint = handlerMethod.getMethod().toGenericString();

        String key = "limit:" + endpoint + ":" + visitor;

        // 5. 在指定时间窗口内计数
        Long count = redisCache.incrementWithWindow(
                key,
                limit.seconds()
        );

        if (count == null) {
            throw new IllegalStateException("限流计数未返回结果");
        }

        // 6. 超过次数，抛出业务异常
        if (count > limit.maxCount()) {
            throw new BusinessException(
                    RespEnum.REQUEST_FREQUENTLY.getCode(),
                    limit.msg()
            );
        }

        // 7. 没超过，允许继续执行
        return true;
    }
}