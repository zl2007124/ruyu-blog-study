package xyz.kuailemao.utils;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.SignatureVerificationException;
import com.auth0.jwt.exceptions.TokenExpiredException;
import com.auth0.jwt.exceptions.JWTVerificationException;
import org.springframework.test.util.ReflectionTestUtils;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

// 只创建 JwtUtils，不启动整个博客，不连接数据库、Redis。
@SpringJUnitConfig(JwtUtils.class)
// 这里的密钥仅供自动化测试使用，不是实际登录密钥。
@TestPropertySource(properties = {
        "jwt.key=local-jwt-test-only-key-32-characters-minimum",
        "jwt.expire=7"
})
class JwtUtilsTest {

    private static final String TEST_KEY =
            "local-jwt-test-only-key-32-characters-minimum";

    @Resource
    private JwtUtils jwtUtils;

    @Test
    void normalTokensHaveExpiry() {
        assertNotNull(JWT.decode(jwtUtils.createToken(123L, "study-user", 0)).getExpiresAt());
    }

    @Test
    void localTestTokenHasNoExpiryAndIsRejectedAfterRestoringNormalMode() {
        JwtUtils localUtils = new JwtUtils();
        ReflectionTestUtils.setField(localUtils, "key", TEST_KEY);
        ReflectionTestUtils.setField(localUtils, "expireDays", 0);
        String token = localUtils.createToken(123L, "study-user", 0);
        assertNull(JWT.decode(token).getExpiresAt());
        assertEquals(123L, localUtils.parseTokenAndGetUserId(token));
        assertThrows(JWTVerificationException.class, () -> jwtUtils.parseTokenAndGetUserId(token));
    }

    @Test
    void negativeExpiryIsRejected() {
        JwtUtils localUtils = new JwtUtils();
        ReflectionTestUtils.setField(localUtils, "expireDays", -1);
        assertThrows(IllegalArgumentException.class, () -> localUtils.createToken(123L, "study-user", 0));
    }

    @Test
    void validTokenReturnsUserId() {
        // 1. 模拟给编号为 123 的用户签发凭证。
        String token = jwtUtils.createToken(123L, "study-user", 0);

        // 2. 调用你写的校验方法。
        Long userId = jwtUtils.parseTokenAndGetUserId(token);

        // 3. 应当读到 123。这里不要求数据库存在这个用户，
        //    因为当前只验证 JWT 工具，账号状态由请求认证阶段检查。
        assertEquals(Long.valueOf(123L), userId);
    }

    @Test
    void changedPayloadIsRejected() {
        String token = jwtUtils.createToken(123L, "study-user", 0);

        // JWT 的三部分用点号分隔：头部.内容.签名。
        String[] parts = token.split("\\.");
        byte[] decodedBytes = Base64.getUrlDecoder().decode(parts[1]);
        String payload = new String(decodedBytes, StandardCharsets.UTF_8);

        // 模拟有人改用户编号，但没有密钥，无法重新签名。
        String changedPayload = payload.replace("\"userId\":123", "\"userId\":999");
        assertNotEquals(payload, changedPayload, "确认这次确实修改了凭证内容");
        String encodedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(changedPayload.getBytes(StandardCharsets.UTF_8));
        String changedToken = parts[0] + "." + encodedPayload + "." + parts[2];

        // 预期必须抛出签名校验异常，才能判定测试通过。
        assertThrows(SignatureVerificationException.class,
                () -> jwtUtils.parseTokenAndGetUserId(changedToken));
    }

    @Test
    void expiredTokenIsRejected() {
        // 用同一测试密钥制作一个签名正确、但一分钟前已过期的凭证。
        // 不用等 7 天，也不用修改项目的真实过期配置。
        String token = JWT.create()
                .withClaim("userId", 123L)
                .withIssuedAt(Date.from(Instant.now().minusSeconds(120)))
                .withExpiresAt(Date.from(Instant.now().minusSeconds(60)))
                .sign(Algorithm.HMAC256(TEST_KEY));

        // 预期必须抛出过期异常。
        assertThrows(TokenExpiredException.class,
                () -> jwtUtils.parseTokenAndGetUserId(token));
    }
}
