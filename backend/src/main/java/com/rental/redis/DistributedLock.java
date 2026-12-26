package com.rental.redis;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Collections;
import java.util.UUID;

/**
 * 基于 Redis SET NX PX 的简易分布式锁。
 * 加锁：SET key token NX PX leaseMillis；解锁：Lua 脚本比较 token 后删除，避免误删他人锁。
 */
@Component
@RequiredArgsConstructor
public class DistributedLock {

    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);

    private final StringRedisTemplate redis;

    /**
     * 自旋加锁：SET key token NX PX leaseMillis，拿到锁返回随机 token，等待超时返回 null
     * NX 保证互斥，PX 设置租约防止持有者宕机后死锁；value 存随机 token 标识“这把锁是谁的”
     */
    public String tryLock(String key, long waitMillis, long leaseMillis) {
        String token = UUID.randomUUID().toString().replace("-", "");
        long deadline = System.currentTimeMillis() + waitMillis;
        do {
            Boolean ok = redis.opsForValue().setIfAbsent(key, token, Duration.ofMillis(leaseMillis));
            if (Boolean.TRUE.equals(ok)) {
                return token;
            }
            try {
                Thread.sleep(40);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return null;
            }
        } while (System.currentTimeMillis() < deadline);
        return null;
    }

    /**
     * 解锁：Lua 脚本原子地“比较 token 再删除”
     * 如果不比较 token 直接 DEL，锁过期自动释放后可能误删其他线程刚拿到的锁；
     * 比较与删除必须是一个原子操作，所以用 Lua（Redis 单线程执行脚本期间不会插入其他命令）
     */
    public void unlock(String key, String token) {
        if (token == null) {
            return;
        }
        redis.execute(UNLOCK_SCRIPT, Collections.singletonList(key), token);
    }
}
