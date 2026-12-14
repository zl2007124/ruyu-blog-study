package xyz.kuailemao.utils;

import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTCreator;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;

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
    public String createToken(Long userId, String username,Integer tokenVersion) {

        if (tokenVersion == null || tokenVersion < 0) {
            throw new IllegalArgumentException("tokenVersion不能小于0");
        }
        if (expireDays < 0) {
            throw new IllegalArgumentException("jwt.expire不能小于0");
        }

        // 1. 准备签名算法和密钥
        Algorithm algorithm = Algorithm.HMAC256(key);

        // 2. expire=0仅用于临时本地测试：不设置过期时间；正常配置为7天。
        Instant now = Instant.now();

        //生成随机编号
        String tokenId = UUID.randomUUID().toString();
        // 3. 放入用户信息，并签名生成 token
        JWTCreator.Builder builder = JWT.create()
                .withJWTId(tokenId)
                .withClaim("userId", userId)
                .withClaim("username", username)
                .withClaim("tokenVersion", tokenVersion)
                .withIssuedAt(Date.from(now));

        if (expireDays > 0) {
            Instant expiresAt = now.plus(expireDays, ChronoUnit.DAYS);
            builder.withExpiresAt(Date.from(expiresAt));
        }
        return builder.sign(algorithm);
    }

    /**
     * 解析 token，校验合法性
     * @param token JWT 字符串
     * @return 校验通过返回 claims 信息，失败抛异常
     */
    public DecodedJWT verifyToken(String token) {

        Algorithm algorithm = Algorithm.HMAC256(key);

        // 校验签名和过期时间，失败会抛异常
        DecodedJWT decodedJWT = JWT.require(algorithm)
                .build()
                .verify(token);

        // 恢复正数有效期后，同时拒绝之前签发的无过期时间测试凭证。
        if (expireDays > 0 && decodedJWT.getExpiresAt() == null) {
            throw new JWTVerificationException("测试凭证已失效，请重新登录");
        }

        Long userId = decodedJWT.getClaim("userId").asLong();

        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("登录凭证缺少有效用户编号");
        }

        String tokenId = decodedJWT.getId();
        if (tokenId == null || tokenId.isBlank()) {
            throw new JWTVerificationException("登录凭证缺少编号，请重新登录");
        }
        Integer tokenVersion = decodedJWT.getClaim("tokenVersion").asInt();
        if (tokenVersion == null || tokenVersion < 0) {
            throw new IllegalArgumentException("tokenVersion不能小于0");
        }
        return decodedJWT;
    }

    public Long parseTokenAndGetUserId(String token) {
        DecodedJWT decodedJWT = verifyToken(token);
        return decodedJWT.getClaim("userId").asLong();
    }
}
