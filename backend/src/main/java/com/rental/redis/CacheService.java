package com.rental.redis;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.HashSet;
import java.util.Set;

/**
 * 基于 Redis 的 JSON 缓存工具。
 * 约定：缓存空对象时写入 "__NULL__" 占位符并设置较短过期时间，用于防止缓存穿透。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CacheService {

    public static final String NULL_MARK = "__NULL__";

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    public String raw(String key) {
        return redis.opsForValue().get(key);
    }

    public <T> T decode(String json, Class<T> clazz) {
        try {
            return objectMapper.readValue(json, clazz);
        } catch (Exception e) {
            log.warn("缓存反序列化失败: {}", e.getMessage());
            return null;
        }
    }

    public <T> T decode(String json, TypeReference<T> typeRef) {
        try {
            return objectMapper.readValue(json, typeRef);
        } catch (Exception e) {
            log.warn("缓存反序列化失败: {}", e.getMessage());
            return null;
        }
    }

    public String encode(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new IllegalStateException("缓存序列化失败", e);
        }
    }

    public void put(String key, Object value, Duration ttl) {
        redis.opsForValue().set(key, encode(value), ttl);
    }

    public void putNull(String key, Duration ttl) {
        redis.opsForValue().set(key, NULL_MARK, ttl);
    }

    public boolean isNullMark(String raw) {
        return NULL_MARK.equals(raw);
    }

    public void evict(String... keys) {
        for (String key : keys) {
            if (key != null) {
                redis.delete(key);
            }
        }
    }

    /**
     * 使用 SCAN 渐进式删除匹配的 key，避免 KEYS 阻塞 Redis
     * KEYS 会遍历全部 key 且阻塞单线程的 Redis；SCAN 游标分批返回，生产环境更安全
     */
    public void evictByPattern(String pattern) {
        Set<String> keys = new HashSet<>();
        ScanOptions options = ScanOptions.scanOptions().match(pattern).count(200).build();
        try (Cursor<String> cursor = redis.scan(options)) {
            while (cursor.hasNext()) {
                keys.add(cursor.next());
            }
        }
        if (!keys.isEmpty()) {
            redis.delete(keys);
        }
    }

    /**
     * Redis 自增序列，首次自增时设置过期时间
     * 订单号/支付单号/工单号里的日内序号用 INCR 生成，Redis 单线程保证并发下不会重号；
     * 数据库同时有唯一索引兜底，首次自增（值为 1）时才设置过期时间，避免每天留下永不过期的 key
     */
    public long incrementSeq(String key, Duration ttl) {
        Long value = redis.opsForValue().increment(key);
        if (value != null && value == 1L) {
            redis.expire(key, ttl);
        }
        return value == null ? 1L : value;
    }
}
