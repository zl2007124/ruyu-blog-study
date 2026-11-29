package xyz.kuailemao.utils;

import org.springframework.stereotype.Component;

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

    // TODO: 注入密钥和过期时间（@Value("${jwt.key}")、@Value("${jwt.expire}")）

    /**
     * 生成 token
     * @param userId 用户 id
     * @param username 用户名
     * @return JWT 字符串
     */
    public String createToken(Long userId, String username) {
        // TODO: 实现 token 生成
        throw new UnsupportedOperationException("TODO: Day 6 实现 createToken");
    }

    /**
     * 解析 token，校验合法性
     * @param token JWT 字符串
     * @return 校验通过返回 claims 信息，失败抛异常
     */
    public Long parseTokenAndGetUserId(String token) {
        // TODO: 实现 token 解析，返回用户 id
        throw new UnsupportedOperationException("TODO: Day 6 实现 parseTokenAndGetUserId");
    }
}
