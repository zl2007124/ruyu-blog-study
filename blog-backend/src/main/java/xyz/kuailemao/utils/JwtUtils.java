package xyz.kuailemao.utils;

import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
/**
 * JWT 工具类（核心，Day 6 实现）。
 *
 * 需要实现的能力：
 * 1. 生成 token：把用户信息（id、username、权限等）用密钥签名成 JWT 字符串
 * 2. 解析 token：校验签名是否有效、是否过期，取出里面的用户信息
 *
 * 提示：用 java-jwt 库（已引入依赖 com.auth0:java-jwt）：
 *   - 生成：JWT.create().withClaim(...).withExpiresAt(...).sign(Algorithm.HMAC256(key))
 *   - 解析：JWTVerifier verifier = JWT.require(Algorithm.HMAC256(key)).build(); verifier.verify(token)
 * 密钥从配置读取（application-dev.yml 里的 jwt.key），用 @Value 注入。
 */
@Component
public class JwtUtils {


     @Value("${jwt.key}")
       private String key;
    @Value("${jwt.expire}")
       private int expireDays;
    /**
     * 生成 token
     * @param userId 用户 id
     * @param username 用户名
     * @return JWT 字符串
     */
    public String createToken(Long userId, String username) {

        // 1. 准备签名算法和密钥
        Algorithm algorithm = Algorithm.HMAC256(key);

        // 2. 计算过期时间
        Instant now = Instant.now();
        Instant expiresAt = now.plus(expireDays, ChronoUnit.DAYS);

        // 3. 放入用户信息，并签名生成 token
        String token = JWT.create()
                .withClaim("userId", userId)
                .withClaim("username", username)
                .withIssuedAt(Date.from(now))
                .withExpiresAt(Date.from(expiresAt))
                .sign(algorithm);

        return token;
    }

    /**
     * 解析 token，校验合法性
     * @param token JWT 字符串
     * @return 校验通过返回 claims 信息，失败抛异常
     */
    public Long parseTokenAndGetUserId(String token) {

        Algorithm algorithm = Algorithm.HMAC256(key);

        // 校验签名和过期时间，失败会抛异常
        DecodedJWT decodedJWT = JWT.require(algorithm)
                .build()
                .verify(token);

        Long userId = decodedJWT.getClaim("userId").asLong();

        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("登录凭证缺少有效用户编号");
        }

        return userId;
    }
}
