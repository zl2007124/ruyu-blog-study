package xyz.kuailemao.service;


import com.auth0.jwt.interfaces.DecodedJWT;
import jakarta.annotation.Resource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import xyz.kuailemao.exceptions.BusinessException;
import xyz.kuailemao.utils.JwtUtils;

import java.time.Duration;
import java.util.Date;


@Service
public class TokenBlacklistService {

    @Resource
    private JwtUtils jwtUtils;

    @Resource
    StringRedisTemplate stringRedisTemplate;

    public void revoke(String token) {
        DecodedJWT decodedJWT = jwtUtils.verifyToken(token);
        String tokenId = decodedJWT.getId();
        Date expiresAt = decodedJWT.getExpiresAt();
        if(expiresAt == null){
            throw new BusinessException("缺少过期时间，请重新登录");
        }
        long remainingMillis = expiresAt.getTime() - System.currentTimeMillis();
        if(remainingMillis <= 0){
            throw new BusinessException("登录凭证已过期，请重新登录");
        }

        String key = "auth:token:blacklist:" + tokenId;
        Duration ttl = Duration.ofMillis(remainingMillis);
        stringRedisTemplate.opsForValue().set(key, "revoked", ttl);
    }

    public boolean isRevoked(String tokenId){
        if(tokenId ==null || tokenId.isBlank())
        {
            throw new BusinessException("登录凭证为空，请重新登录");
        }

        String key = "auth:token:blacklist:" + tokenId;
        Boolean exists = stringRedisTemplate.hasKey(key);
        if(exists ==null){
            throw new IllegalStateException("登录凭证状态未知，请重新登录");
        }
        return exists;
    }

}
