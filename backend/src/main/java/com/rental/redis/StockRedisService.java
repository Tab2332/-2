package com.rental.redis;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.rental.entity.ComputerStock;
import com.rental.mapper.ComputerStockMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * 库存的 Redis 原子操作：
 * - rental:stock:{computerId} 保存当前可租数量，未命中时从数据库懒加载；
 * - 扣减通过 Lua 脚本在 Redis 内原子完成（读取 + 判断 + 扣减），防止高并发超租；
 * - 实际数据库更新仍使用 available >= 1 的条件更新兜底，Redis 与数据库双重保障。
 */
@Service
@RequiredArgsConstructor
public class StockRedisService {

    /**
     * 库存扣减不能“先 GET 再 DECR”：两条命令之间可能被其他请求插入，导致超卖。
     * Lua 脚本在 Redis 中作为一个整体原子执行：key 不存在返回 -2、库存不足返回 -1、否则 decrby 并返回剩余数量
     */
    private static final DefaultRedisScript<Long> DEDUCT_SCRIPT = new DefaultRedisScript<>(
            "local cur = redis.call('get', KEYS[1]) " +
            "if not cur then return -2 end " +
            "if tonumber(cur) < tonumber(ARGV[1]) then return -1 end " +
            "return redis.call('decrby', KEYS[1], tonumber(ARGV[1]))",
            Long.class);

    private final StringRedisTemplate redis;
    private final ComputerStockMapper stockMapper;

    public void ensureKey(Long computerId) {
        String key = RedisKeys.stock(computerId);
        if (Boolean.TRUE.equals(redis.hasKey(key))) {
            return;
        }
        ComputerStock stock = stockMapper.selectOne(new QueryWrapper<ComputerStock>().eq("computer_id", computerId));
        int available = (stock == null || stock.getAvailable() == null) ? 0 : stock.getAvailable();
        redis.opsForValue().setIfAbsent(key, String.valueOf(available), Duration.ofHours(24));
    }

    /**
     * 原子扣减库存
     *
     * @return 扣减后的剩余数量；-1 表示库存不足
     */
    public long deduct(Long computerId, int quantity) {
        String key = RedisKeys.stock(computerId);
        ensureKey(computerId);
        Long result = redis.execute(DEDUCT_SCRIPT, Collections.singletonList(key), String.valueOf(quantity));
        if (result != null && result == -2L) {
            ensureKey(computerId);
            result = redis.execute(DEDUCT_SCRIPT, Collections.singletonList(key), String.valueOf(quantity));
        }
        return result == null ? -1L : result;
    }

    /**
     * 归还库存（取消订单 / 回滚补偿时调用）
     * 补偿分两种：key 还在就 INCR 加回去；key 不在（已过期/被重置）时直接从数据库重新加载，
     * 因为数据库侧此时已经完成回补，保证 Redis 与数据库最终一致
     */
    public void restore(Long computerId, int quantity) {
        String key = RedisKeys.stock(computerId);
        if (Boolean.TRUE.equals(redis.hasKey(key))) {
            redis.opsForValue().increment(key, quantity);
        } else {
            // key 不存在时直接从数据库重新加载，数据库侧此时已完成回补
            ensureKey(computerId);
        }
    }

    /**
     * 删除缓存，下次访问从数据库重新加载（数据库事务提交后调用，保证最终一致）
     */
    public void reset(Long computerId) {
        redis.delete(RedisKeys.stock(computerId));
    }

    public int getAvailable(Long computerId) {
        ensureKey(computerId);
        String value = redis.opsForValue().get(RedisKeys.stock(computerId));
        try {
            return value == null ? 0 : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * 批量读取实时库存：一次 MGET 取回所有 key，仅对缺失的 key 懒加载，避免列表页逐条往返 Redis
     */
    public Map<Long, Integer> getAvailableBatch(Collection<Long> computerIds) {
        Map<Long, Integer> result = new HashMap<>();
        if (computerIds == null || computerIds.isEmpty()) {
            return result;
        }
        List<Long> ids = new ArrayList<>(new LinkedHashSet<>(computerIds));
        List<String> keys = new ArrayList<>(ids.size());
        for (Long id : ids) {
            keys.add(RedisKeys.stock(id));
        }
        List<String> values = redis.opsForValue().multiGet(keys);
        for (int i = 0; i < ids.size(); i++) {
            Long id = ids.get(i);
            String value = values == null ? null : values.get(i);
            if (value == null) {
                ensureKey(id);
                value = redis.opsForValue().get(RedisKeys.stock(id));
            }
            int available;
            try {
                available = value == null ? 0 : Integer.parseInt(value);
            } catch (NumberFormatException e) {
                available = 0;
            }
            result.put(id, available);
        }
        return result;
    }
}
