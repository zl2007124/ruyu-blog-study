package xyz.kuailemao.utils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * Redis 缓存工具类（Day 10 实现）。
 *
 * 封装 RedisTemplate 的常用操作，让业务代码不用直接操作 RedisTemplate。
 * 建议封装：set、get、delete、expire、increment（自增）、hasKey 等。
 *
 * 学习点：
 * - 缓存 key 统一命名规范（如 "blog:article:1"），方便管理和排查
 * - 序列化方式（JSON，方便阅读；JDK 默认序列化不直观）
 */
@Component
public class RedisCache {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    /**
     * 写入缓存（带过期时间）
     */
    public void set(String key, Object value, long timeout, TimeUnit unit) {
        // TODO: Day 10 实现
        throw new UnsupportedOperationException("TODO: Day 10 实现 set");
    }

    /**
     * 读取缓存
     */
    public <T> T get(String key) {
        // TODO: Day 10 实现
        throw new UnsupportedOperationException("TODO: Day 10 实现 get");
    }

    /**
     * 删除缓存
     */
    public void delete(String key) {
        // TODO: Day 10 实现
        throw new UnsupportedOperationException("TODO: Day 10 实现 delete");
    }

    /**
     * 自增（用于浏览量、限流计数等场景）
     */
    public Long increment(String key) {
        // TODO: Day 10 实现
        throw new UnsupportedOperationException("TODO: Day 10 实现 increment");
    }
}
