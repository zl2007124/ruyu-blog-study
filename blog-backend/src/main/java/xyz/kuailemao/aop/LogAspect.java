package xyz.kuailemao.aop;

import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

/**
 * 操作日志切面（Day 13 实现）。
 *
 * 作用：配合 @LogAnnotation 注解，自动记录"谁在什么时间调用了哪个方法"。
 *
 * 需要实现：
 * 1. 定义切点：匹配所有标注了 @LogAnnotation 的方法
 * 2. 环绕通知 @Around：方法执行前后获取操作信息（模块、操作、耗时、当前用户、IP）
 * 3. 把日志写入日志表（或先打日志输出，进阶再入库）
 *
 * 学习点：@Aspect + @Around + 切点表达式；环绕通知如何拿到方法参数和注解。
 */
@Aspect
@Component
public class LogAspect {

    // TODO: Day 13 实现 —— 定义切点 + 环绕通知
}
