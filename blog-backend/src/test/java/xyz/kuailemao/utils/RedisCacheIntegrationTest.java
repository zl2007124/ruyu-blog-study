package xyz.kuailemao.utils;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import xyz.kuailemao.config.RedisConfig;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

// 只加载 Redis 相关组件，使用项目配置，不启动后端或连接 MySQL。
@SpringBootTest(classes = RedisCacheIntegrationTest.Config.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE)
class RedisCacheIntegrationTest {

    @Configuration(proxyBeanMethods = false)
    @Import({RedisConfig.class, RedisCache.class})
    @ImportAutoConfiguration(RedisAutoConfiguration.class)
    static class Config {
    }

    @Autowired
    private RedisCache redisCache;

    // 每个测试使用随机名称，只删除自己创建的数据。
    private final String key = "study:test:redis:" + UUID.randomUUID();

    @AfterEach
    void cleanup() {
        redisCache.delete(key);
    }

    @Test
    void savedValueCanBeRead() {
        assertNull(redisCache.get(key));
        redisCache.set(key, "hello Redis", 30, TimeUnit.SECONDS);
        assertEquals("hello Redis", redisCache.get(key));
    }

    @Test
    void deletedValueCannotBeRead() {
        redisCache.set(key, "delete me", 30, TimeUnit.SECONDS);
        assertEquals("delete me", redisCache.get(key));
        redisCache.delete(key);
        assertNull(redisCache.get(key));
    }

    @Test
    void valueExpiresAutomatically() throws InterruptedException {
        redisCache.set(key, "expire me", 1, TimeUnit.SECONDS);
        assertEquals("expire me", redisCache.get(key));

        // 最多等待5秒，确认没有调用 delete 时，Redis也会自动过期。
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        Object value;
        do {
            Thread.sleep(100);
            value = redisCache.get(key);
        } while (value != null && System.nanoTime() < deadline);

        assertNull(value, "设置的过期时间应当生效");
    }
}
