package com.rental.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rental.entity.SysUser;
import com.rental.redis.RedisKeys;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Set;
import java.util.UUID;

/**
 * 登录令牌管理：JWT 负责签名与过期时间，Redis 保存有效令牌白名单。
 * 退出登录、管理员禁用账号时会删除 Redis 中的令牌，使 JWT 立即失效（自动过期由 TTL 控制）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TokenService {

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final JwtUtil jwtUtil;

    /**
     * 登录成功后签发令牌。
     * JWT 自带签名和过期时间，但签发后在过期前无法撤销；这里额外把 jti 写入 Redis 白名单
     * （rental:token:{jti}，TTL 与 JWT 一致），并把 jti 放进 rental:user:tokens:{userId} 集合，
     * 从而支持“退出登录只删当前令牌”和“禁用/改密一次踢出全部令牌”
     */
    public String createToken(SysUser user) {
        String jti = UUID.randomUUID().toString().replace("-", "");
        LoginUser loginUser = new LoginUser(user.getId(), user.getUsername(), user.getNickname(), user.getRole(), jti);
        String token = jwtUtil.generate(loginUser);
        long ttl = jwtUtil.getExpireSeconds();
        try {
            redis.opsForValue().set(RedisKeys.token(jti), objectMapper.writeValueAsString(loginUser), Duration.ofSeconds(ttl));
        } catch (Exception e) {
            throw new IllegalStateException("写入登录令牌失败", e);
        }
        String userTokensKey = RedisKeys.userTokens(user.getId());
        redis.opsForSet().add(userTokensKey, jti);
        redis.expire(userTokensKey, Duration.ofSeconds(ttl + 60));
        return token;
    }

    /**
     * 解析并校验令牌：签名正确、未过期，并且 Redis 中存在对应白名单记录
     */
    public LoginUser parseAndValidate(String token) {
        try {
            Claims claims = jwtUtil.parse(token);
            String jti = claims.getId();
            if (jti == null) {
                return null;
            }
            String json = redis.opsForValue().get(RedisKeys.token(jti));
            if (json == null) {
                return null;
            }
            LoginUser user = objectMapper.readValue(json, LoginUser.class);
            if (user.getJti() == null) {
                user.setJti(jti);
            }
            return user;
        } catch (Exception e) {
            log.debug("令牌校验失败: {}", e.getMessage());
            return null;
        }
    }

    public void logout(LoginUser user) {
        if (user == null) {
            return;
        }
        redis.delete(RedisKeys.token(user.getJti()));
        redis.opsForSet().remove(RedisKeys.userTokens(user.getUserId()), user.getJti());
    }

    /**
     * 强制某用户全部令牌下线（禁用账号、重置密码时使用）
     */
    public void kickOut(Long userId) {
        Set<String> jtis = redis.opsForSet().members(RedisKeys.userTokens(userId));
        if (jtis != null) {
            for (String jti : jtis) {
                redis.delete(RedisKeys.token(jti));
            }
        }
        redis.delete(RedisKeys.userTokens(userId));
    }
}
