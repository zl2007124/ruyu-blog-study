package xyz.kuailemao.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.Collections;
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

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    private final ObjectMapper cacheObjectMapper = new ObjectMapper();

    public Long incrementWithInitialValue(String key, long initialValue) {

        String scriptText = """
            if redis.call('EXISTS', KEYS[1]) == 0 then
                redis.call('SET', KEYS[1], ARGV[1])
            end

            return redis.call('INCR', KEYS[1])
            """;

        DefaultRedisScript<Long> script =
                new DefaultRedisScript<>(scriptText, Long.class);

        return stringRedisTemplate.execute(
                script,
                Collections.singletonList(key),
                String.valueOf(initialValue)
        );
    }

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
        return redisTemplate.opsForValue().increment(key);
    }
    public Boolean expire(String key, long timeout, TimeUnit unit) {
        return redisTemplate.expire(key, timeout, unit);
    }
    public Long incrementWithWindow(String key, int seconds) {

        if (seconds <= 0) {
            throw new IllegalArgumentException("限流时间必须大于0");
        }

        String scriptText = """
            local count = redis.call('INCR', KEYS[1])
            if count == 1 then
                redis.call('EXPIRE', KEYS[1], ARGV[1])
            end
            return count
            """;

        DefaultRedisScript<Long> script =
                new DefaultRedisScript<>(scriptText, Long.class);

        return stringRedisTemplate.execute(
                script,
                Collections.singletonList(key),
                String.valueOf(seconds)
        );
    }
}
