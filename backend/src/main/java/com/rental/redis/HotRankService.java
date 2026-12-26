package com.rental.redis;

import com.rental.entity.Computer;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 热门租赁排行榜：使用 Redis ZSet（rental:hot:rank）按租赁热度排序。
 * 订单审核通过时 ZINCRBY +1，榜单查询使用 ZREVRANGE 取前 N 名。
 */
@Service
@RequiredArgsConstructor
public class HotRankService {

    private final StringRedisTemplate redis;

    @Data
    @AllArgsConstructor
    public static class RankItem {
        private Long computerId;
        private long score;
    }

    /**
     * 审核通过时调用：ZINCRBY 把该电脑的累计成交热度 +1
     * 只在“审核通过（真正成交）”时加分，避免下单/取消把榜单刷乱；ZINCRBY O(log N)，不用扫库
     */
    public void increment(Long computerId) {
        if (computerId != null) {
            redis.opsForZSet().incrementScore(RedisKeys.HOT_RANK, String.valueOf(computerId), 1D);
        }
    }

    public void remove(Long computerId) {
        if (computerId != null) {
            redis.opsForZSet().remove(RedisKeys.HOT_RANK, String.valueOf(computerId));
        }
    }

    /**
     * 根据数据库中的累计租赁次数重建排行榜（初始化或缓存丢失时使用）
     * Redis 未做持久化，ZSet 丢失或数据漂移时以数据库 rent_count 为准重建，保证可恢复
     */
    public void rebuild(List<Computer> computers) {
        redis.delete(RedisKeys.HOT_RANK);
        if (computers == null) {
            return;
        }
        for (Computer c : computers) {
            int count = c.getRentCount() == null ? 0 : c.getRentCount();
            if (count > 0) {
                redis.opsForZSet().add(RedisKeys.HOT_RANK, String.valueOf(c.getId()), count);
            }
        }
    }

    public boolean isEmpty() {
        Long size = redis.opsForZSet().zCard(RedisKeys.HOT_RANK);
        return size == null || size == 0L;
    }

    /**
     * 取前 limit 名（ZREVRANGE ... WITHSCORES，按 score 降序）
     * ZSet 的 member 是电脑 ID、score 是累计成交次数，天然有序；取榜 O(log N + M)，再批量查库拼装 VO
     */
    public List<RankItem> top(int limit) {
        Set<ZSetOperations.TypedTuple<String>> tuples =
                redis.opsForZSet().reverseRangeWithScores(RedisKeys.HOT_RANK, 0, limit - 1);
        List<RankItem> list = new ArrayList<>();
        if (tuples == null) {
            return list;
        }
        for (ZSetOperations.TypedTuple<String> tuple : tuples) {
            try {
                long score = tuple.getScore() == null ? 0L : tuple.getScore().longValue();
                list.add(new RankItem(Long.parseLong(tuple.getValue()), score));
            } catch (Exception ignore) {
                // 忽略脏数据
            }
        }
        return list;
    }
}
