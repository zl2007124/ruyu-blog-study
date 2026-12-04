package xyz.kuailemao.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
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

    private final ObjectMapper cacheObjectMapper = new ObjectMapper();
    /**
     * 写入缓存（带过期时间）
     */
    public void set(
            String key,
            Object value,
            long timeout,
            TimeUnit unit) {

        redisTemplate.opsForValue().set(key, value, timeout, unit);
    }

    /**
     * 读取缓存
     */
    public Object get(String key) {
        return redisTemplate.opsForValue().get(key);
    }
    public <T> T get(String key, Class<T> type) {

        Object value = redisTemplate.opsForValue().get(key);

        if (value == null) {
            return null;
        }

        return cacheObjectMapper.convertValue(value, type);
    }
    /**
     * 删除缓存
     */
    public void delete(String key) {
        redisTemplate.delete(key);
    }

    /**
     * 自增（用于浏览量、限流计数等场景）
     */
    public Long increment(String key) {
        // TODO: Day 10 实现
        throw new UnsupportedOperationException("TODO: Day 10 实现 increment");
    }
}
