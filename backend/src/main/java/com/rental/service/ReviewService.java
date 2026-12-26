package com.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rental.common.BizException;
import com.rental.common.OrderStatus;
import com.rental.common.PageResult;
import com.rental.common.TxUtils;
import com.rental.dto.ReviewDTO;
import com.rental.entity.Computer;
import com.rental.entity.RentalOrder;
import com.rental.entity.Review;
import com.rental.entity.SysUser;
import com.rental.mapper.ComputerMapper;
import com.rental.mapper.RentalOrderMapper;
import com.rental.mapper.ReviewMapper;
import com.rental.mapper.SysUserMapper;
import com.rental.redis.CacheService;
import com.rental.redis.RedisKeys;
import com.rental.security.UserContext;
import com.rental.vo.ReviewVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 评价服务：已完成订单评价一次，实时重算电脑平均评分；管理员可回复/删除
 */
@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewMapper reviewMapper;
    private final RentalOrderMapper orderMapper;
    private final ComputerMapper computerMapper;
    private final SysUserMapper userMapper;
    private final CacheService cacheService;

    /**
     * 评价的约束是“每单一次”：业务层先查重，数据库再以 order_id 唯一索引兜底，
     * 并发重复提交时捕获 DuplicateKeyException 转成友好提示；评价成功后重算电脑的平均评分与评价数，并清理详情/热门缓存
     */
    @Transactional(rollbackFor = Exception.class)
    public Review addReview(Long orderId, ReviewDTO dto) {
        Long userId = UserContext.getUserId();
        RentalOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BizException("订单不存在");
        }
        if (!order.getUserId().equals(userId)) {
            throw new BizException(403, "无权评价该订单");
        }
        if (order.getStatus() != OrderStatus.COMPLETED) {
            throw new BizException("订单完成后才能评价");
        }
        Long exists = reviewMapper.selectCount(new QueryWrapper<Review>().eq("order_id", orderId));
        if (exists != null && exists > 0) {
            throw new BizException("该订单已评价过了");
        }
        Review review = new Review();
        review.setOrderId(orderId);
        review.setUserId(userId);
        review.setComputerId(order.getComputerId());
        review.setRating(dto.getRating());
        review.setContent(dto.getContent().trim());
        review.setCreateTime(LocalDateTime.now());
        try {
            reviewMapper.insert(review);
        } catch (DuplicateKeyException e) {
            // 并发重复提交时由 order_id 唯一索引兜底
            throw new BizException("该订单已评价过了");
        }
        refreshComputerRating(order.getComputerId());
        Long computerId = order.getComputerId();
        TxUtils.afterCommit(() -> cacheService.evict(RedisKeys.computerDetail(computerId), RedisKeys.COMPUTER_HOT));
        return review;
    }

    private void refreshComputerRating(Long computerId) {
        List<Review> reviews = reviewMapper.selectList(new QueryWrapper<Review>().eq("computer_id", computerId));
        int count = reviews.size();
        BigDecimal avg;
        if (count == 0) {
            avg = new BigDecimal("5.0");
        } else {
            int sum = 0;
            for (Review r : reviews) {
                sum += r.getRating() == null ? 0 : r.getRating();
            }
            avg = BigDecimal.valueOf(sum).divide(BigDecimal.valueOf(count), 1, RoundingMode.HALF_UP);
        }
        computerMapper.updateRating(computerId, avg, count);
    }

    // ==================== 管理端 ====================

    public PageResult<ReviewVO> pageAdmin(long page, long size, String keyword) {
        QueryWrapper<Review> wrapper = new QueryWrapper<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            wrapper.like("content", kw);
        }
        wrapper.orderByDesc("create_time").orderByDesc("id");
        Page<Review> result = reviewMapper.selectPage(new Page<>(page, Math.min(size, 100)), wrapper);
        List<Review> records = result.getRecords();
        Map<Long, SysUser> userMap = new HashMap<>();
        Map<Long, Computer> computerMap = new HashMap<>();
        if (!records.isEmpty()) {
            Set<Long> userIds = records.stream().map(Review::getUserId).collect(Collectors.toSet());
            Set<Long> computerIds = records.stream().map(Review::getComputerId).collect(Collectors.toSet());
            for (SysUser u : userMapper.selectBatchIds(userIds)) {
                userMap.put(u.getId(), u);
            }
            for (Computer c : computerMapper.selectBatchIds(computerIds)) {
                computerMap.put(c.getId(), c);
            }
        }
        List<ReviewVO> vos = new ArrayList<>();
        for (Review r : records) {
            ReviewVO vo = new ReviewVO();
            BeanUtils.copyProperties(r, vo);
            SysUser u = userMap.get(r.getUserId());
            if (u != null) {
                vo.setUsername(u.getUsername());
                vo.setNickname(u.getNickname());
                vo.setAvatar(u.getAvatar());
            }
            Computer c = computerMap.get(r.getComputerId());
            if (c != null) {
                vo.setComputerName(c.getName());
            }
            vos.add(vo);
        }
        return PageResult.of(vos, result.getTotal(), page, size);
    }

    @Transactional(rollbackFor = Exception.class)
    public void reply(Long id, String reply) {
        Review review = reviewMapper.selectById(id);
        if (review == null) {
            throw new BizException("评价不存在");
        }
        Review update = new Review();
        update.setId(id);
        update.setReply(reply.trim());
        update.setReplyTime(LocalDateTime.now());
        reviewMapper.updateById(update);
        Long computerId = review.getComputerId();
        TxUtils.afterCommit(() -> cacheService.evict(RedisKeys.computerDetail(computerId)));
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Review review = reviewMapper.selectById(id);
        if (review == null) {
            throw new BizException("评价不存在");
        }
        reviewMapper.deleteById(id);
        refreshComputerRating(review.getComputerId());
        Long computerId = review.getComputerId();
        TxUtils.afterCommit(() -> cacheService.evict(RedisKeys.computerDetail(computerId), RedisKeys.COMPUTER_HOT));
    }
}
