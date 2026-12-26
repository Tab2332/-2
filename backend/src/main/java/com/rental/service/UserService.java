package com.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rental.common.BizException;
import com.rental.common.OrderStatus;
import com.rental.common.PageResult;
import com.rental.dto.ChangePasswordDTO;
import com.rental.dto.UpdateProfileDTO;
import com.rental.entity.Computer;
import com.rental.entity.ComputerFavorite;
import com.rental.entity.RentalOrder;
import com.rental.entity.SysUser;
import com.rental.mapper.ComputerFavoriteMapper;
import com.rental.mapper.ComputerMapper;
import com.rental.mapper.PaymentRecordMapper;
import com.rental.mapper.RentalOrderMapper;
import com.rental.mapper.SysUserMapper;
import com.rental.redis.CacheService;
import com.rental.redis.RedisKeys;
import com.rental.security.TokenService;
import com.rental.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 用户服务：个人资料、密码、收藏，以及管理员侧的用户管理
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private static final String DEFAULT_PASSWORD = "123456";

    private final SysUserMapper userMapper;
    private final RentalOrderMapper orderMapper;
    private final PaymentRecordMapper paymentMapper;
    private final ComputerFavoriteMapper favoriteMapper;
    private final ComputerMapper computerMapper;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final CacheService cacheService;

    public UserVO toVO(SysUser user, boolean withStats) {
        UserVO vo = new UserVO();
        BeanUtils.copyProperties(user, vo);
        if (withStats) {
            Long userId = user.getId();
            long orderCount = count(orderMapper.selectCount(new QueryWrapper<RentalOrder>().eq("user_id", userId)));
            long rentingCount = count(orderMapper.selectCount(new QueryWrapper<RentalOrder>()
                    .eq("user_id", userId).in("status", OrderStatus.RENTING, OrderStatus.RETURNING)));
            long completedCount = count(orderMapper.selectCount(new QueryWrapper<RentalOrder>()
                    .eq("user_id", userId).eq("status", OrderStatus.COMPLETED)));
            BigDecimal spent = paymentMapper.sumNetRevenueByUser(userId);
            long favoriteCount = count(favoriteMapper.selectCount(new QueryWrapper<ComputerFavorite>().eq("user_id", userId)));
            vo.setOrderCount(orderCount);
            vo.setRentingCount(rentingCount);
            vo.setCompletedCount(completedCount);
            vo.setTotalSpent(spent == null ? BigDecimal.ZERO : spent);
            vo.setFavoriteCount(favoriteCount);
        }
        return vo;
    }

    public UserVO getProfile(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(401, "用户不存在或登录已失效");
        }
        return toVO(user, true);
    }

    public UserVO updateProfile(Long userId, UpdateProfileDTO dto) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(401, "用户不存在或登录已失效");
        }
        SysUser update = new SysUser();
        update.setId(userId);
        update.setNickname(dto.getNickname().trim());
        update.setPhone(emptyToNull(dto.getPhone()));
        update.setEmail(emptyToNull(dto.getEmail()));
        update.setGender(dto.getGender() == null ? 0 : dto.getGender());
        if (dto.getAvatar() != null && !dto.getAvatar().trim().isEmpty()) {
            update.setAvatar(dto.getAvatar().trim());
        }
        update.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(update);
        return getProfile(userId);
    }

    public void changePassword(Long userId, ChangePasswordDTO dto) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(401, "用户不存在或登录已失效");
        }
        if (!passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
            throw new BizException("原密码不正确");
        }
        if (passwordEncoder.matches(dto.getNewPassword(), user.getPassword())) {
            throw new BizException("新密码不能与原密码相同");
        }
        SysUser update = new SysUser();
        update.setId(userId);
        update.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        update.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(update);
        // 密码修改后使全部登录令牌失效，需要重新登录
        tokenService.kickOut(userId);
    }

    /**
     * 收藏 / 取消收藏
     *
     * @return 收藏后的状态：true 已收藏，false 已取消
     */
    public boolean toggleFavorite(Long userId, Long computerId) {
        Computer computer = computerMapper.selectById(computerId);
        if (computer == null || computer.getStatus() == null || computer.getStatus() != 1) {
            throw new BizException("电脑不存在或已下架");
        }
        ComputerFavorite existing = favoriteMapper.selectOne(new QueryWrapper<ComputerFavorite>()
                .eq("user_id", userId).eq("computer_id", computerId));
        if (existing != null) {
            favoriteMapper.deleteById(existing.getId());
            return false;
        }
        ComputerFavorite favorite = new ComputerFavorite();
        favorite.setUserId(userId);
        favorite.setComputerId(computerId);
        favorite.setCreateTime(LocalDateTime.now());
        try {
            favoriteMapper.insert(favorite);
        } catch (DuplicateKeyException e) {
            // 唯一索引冲突说明已收藏（如并发重复点击），视为幂等成功
            return true;
        }
        return true;
    }

    // ==================== 管理员侧 ====================

    /**
     * 管理端用户列表
     * 订单数与累计消费不再逐行查询（一页 10 人需 21 次 SQL，N+1 问题），
     * 而是把当前页的用户 ID 传进去，用两条 GROUP BY user_id 聚合 SQL 一次取回，共 3 次 SQL
     */
    public PageResult<UserVO> pageUsers(long page, long size, String keyword, Integer status) {
        QueryWrapper<SysUser> wrapper = new QueryWrapper<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like("username", kw).or().like("nickname", kw).or().like("phone", kw));
        }
        if (status != null) {
            wrapper.eq("status", status);
        }
        wrapper.orderByDesc("create_time");
        long safeSize = Math.min(Math.max(size, 1), 100);
        Page<SysUser> result = userMapper.selectPage(new Page<>(page, safeSize), wrapper);
        List<SysUser> users = result.getRecords();
        Map<Long, Long> orderCountMap = new HashMap<>();
        Map<Long, BigDecimal> spentMap = new HashMap<>();
        if (!users.isEmpty()) {
            List<Long> userIds = users.stream().map(SysUser::getId).collect(Collectors.toList());
            for (Map<String, Object> row : orderMapper.selectUserOrderCounts(userIds)) {
                orderCountMap.put(toLong(row.get("userId")), toLong(row.get("cnt")));
            }
            for (Map<String, Object> row : paymentMapper.sumNetRevenueByUsers(userIds)) {
                Object total = row.get("total");
                spentMap.put(toLong(row.get("userId")), total == null ? BigDecimal.ZERO : new BigDecimal(total.toString()));
            }
        }
        List<UserVO> records = new ArrayList<>();
        for (SysUser user : users) {
            UserVO vo = toVO(user, false);
            vo.setOrderCount(orderCountMap.getOrDefault(user.getId(), 0L));
            vo.setTotalSpent(spentMap.getOrDefault(user.getId(), BigDecimal.ZERO));
            records.add(vo);
        }
        return PageResult.of(records, result.getTotal(), page, safeSize);
    }

    public void updateStatus(Long operatorId, Long userId, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BizException("状态参数不正确");
        }
        if (userId.equals(operatorId)) {
            throw new BizException("不能修改自己的账号状态");
        }
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        if ("ADMIN".equals(user.getRole())) {
            throw new BizException("不能禁用管理员账号");
        }
        SysUser update = new SysUser();
        update.setId(userId);
        update.setStatus(status);
        update.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(update);
        if (status == 0) {
            tokenService.kickOut(userId);
        }
        cacheService.evict(RedisKeys.STATS_DASHBOARD);
    }

    public void resetPassword(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        SysUser update = new SysUser();
        update.setId(userId);
        update.setPassword(passwordEncoder.encode(DEFAULT_PASSWORD));
        update.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(update);
        tokenService.kickOut(userId);
    }

    private long toLong(Object value) {
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        return value == null ? 0L : Long.parseLong(value.toString());
    }

    private long count(Long value) {
        return value == null ? 0L : value;
    }

    private String emptyToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
