package com.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.rental.common.OrderStatus;
import com.rental.entity.Computer;
import com.rental.entity.ComputerStock;
import com.rental.entity.PaymentRecord;
import com.rental.entity.RentalOrder;
import com.rental.entity.ServiceTicket;
import com.rental.entity.SysUser;
import com.rental.mapper.ComputerMapper;
import com.rental.mapper.ComputerStockMapper;
import com.rental.mapper.MaintenanceRecordMapper;
import com.rental.mapper.PaymentRecordMapper;
import com.rental.mapper.RentalOrderMapper;
import com.rental.mapper.ServiceTicketMapper;
import com.rental.mapper.SysUserMapper;
import com.rental.redis.CacheService;
import com.rental.redis.RedisKeys;
import com.rental.vo.DashboardVO;
import com.rental.vo.NameValue;
import com.rental.vo.OrderVO;
import com.rental.vo.OverviewVO;
import com.rental.vo.TrendPoint;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据统计服务：管理端数据看板汇总，结果整体缓存到 Redis（2 分钟），业务变更时主动失效
 */
@Service
@RequiredArgsConstructor
public class StatsService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("MM-dd");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Duration CACHE_TTL = Duration.ofMinutes(2);
    private static final int TREND_DAYS = 30;

    private final SysUserMapper userMapper;
    private final ComputerMapper computerMapper;
    private final ComputerStockMapper stockMapper;
    private final RentalOrderMapper orderMapper;
    private final PaymentRecordMapper paymentMapper;
    private final ServiceTicketMapper ticketMapper;
    private final MaintenanceRecordMapper maintenanceMapper;
    private final ComputerService computerService;
    private final OrderService orderService;
    private final CacheService cacheService;

    /**
     * 管理端数据看板
     * 净营收口径 = 成功入账流水（biz_type 1 订单首付 + 2 续租支付）之和 − 退款流水（biz_type 3）之和；
     * 今日/本月按 pay_time 过滤；结果整体缓存到 rental:stats:dashboard 2 分钟，业务写操作提交后清理缓存
     */
    public DashboardVO dashboard() {
        String raw = cacheService.raw(RedisKeys.STATS_DASHBOARD);
        if (raw != null) {
            DashboardVO cached = cacheService.decode(raw, DashboardVO.class);
            if (cached != null) {
                return cached;
            }
        }
        DashboardVO vo = buildDashboard();
        cacheService.put(RedisKeys.STATS_DASHBOARD, vo, CACHE_TTL);
        return vo;
    }

    public void evict() {
        cacheService.evict(RedisKeys.STATS_DASHBOARD);
    }

    private DashboardVO buildDashboard() {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime monthStart = today.withDayOfMonth(1).atStartOfDay();
        LocalDateTime trendStart = today.minusDays(TREND_DAYS - 1L).atStartOfDay();

        DashboardVO vo = new DashboardVO();

        // ---------- 总览指标 ----------
        OverviewVO ov = new OverviewVO();
        ov.setUserCount(count(userMapper.selectCount(null)));
        ov.setComputerCount(count(computerMapper.selectCount(null)));
        ov.setOnShelfCount(count(computerMapper.selectCount(new QueryWrapper<Computer>().eq("status", 1))));
        ov.setOrderCount(count(orderMapper.selectCount(null)));
        ov.setPendingPayCount(count(orderMapper.selectCount(new QueryWrapper<RentalOrder>().eq("status", OrderStatus.PENDING_PAY))));
        ov.setPendingReviewCount(count(orderMapper.selectCount(new QueryWrapper<RentalOrder>().eq("status", OrderStatus.PENDING_REVIEW))));
        ov.setRentingCount(count(orderMapper.selectCount(new QueryWrapper<RentalOrder>().in("status", OrderStatus.RENTING, OrderStatus.RETURNING))));
        ov.setPendingReturnCount(count(orderMapper.selectCount(new QueryWrapper<RentalOrder>().eq("status", OrderStatus.RETURNING))));
        ov.setCompletedCount(count(orderMapper.selectCount(new QueryWrapper<RentalOrder>().eq("status", OrderStatus.COMPLETED))));
        ov.setTotalRevenue(nvl(paymentMapper.sumNetRevenueAll()));
        ov.setTodayRevenue(nvl(paymentMapper.sumNetRevenueSince(todayStart)));
        ov.setMonthRevenue(nvl(paymentMapper.sumNetRevenueSince(monthStart)));
        ov.setTodayOrders(count(orderMapper.selectCount(new QueryWrapper<RentalOrder>().ge("create_time", todayStart))));
        ov.setTodayNewUsers(count(userMapper.selectCount(new QueryWrapper<SysUser>().ge("create_time", todayStart))));
        long totalStock = 0;
        long availableStock = 0;
        long rentedStock = 0;
        for (ComputerStock s : stockMapper.selectList(null)) {
            totalStock += s.getTotal() == null ? 0 : s.getTotal();
            availableStock += s.getAvailable() == null ? 0 : s.getAvailable();
            rentedStock += s.getRented() == null ? 0 : s.getRented();
        }
        ov.setTotalStock(totalStock);
        ov.setAvailableStock(availableStock);
        ov.setRentedStock(rentedStock);
        ov.setOpenTickets(count(ticketMapper.selectCount(new QueryWrapper<ServiceTicket>().ne("status", 2))));
        ov.setMaintenanceCount(count(maintenanceMapper.selectCount(new QueryWrapper<com.rental.entity.MaintenanceRecord>().eq("status", 0))));
        vo.setOverview(ov);

        // ---------- 最近 30 天趋势 ----------
        Map<String, long[]> orderCounts = new HashMap<>();
        Map<String, long[]> userCounts = new HashMap<>();
        Map<String, BigDecimal> revenueMap = new HashMap<>();
        for (RentalOrder o : orderMapper.selectList(new QueryWrapper<RentalOrder>()
                .select("id", "create_time").ge("create_time", trendStart))) {
            if (o.getCreateTime() != null) {
                orderCounts.computeIfAbsent(o.getCreateTime().toLocalDate().format(DATE), k -> new long[1])[0]++;
            }
        }
        for (SysUser u : userMapper.selectList(new QueryWrapper<SysUser>()
                .select("id", "create_time").ge("create_time", trendStart))) {
            if (u.getCreateTime() != null) {
                userCounts.computeIfAbsent(u.getCreateTime().toLocalDate().format(DATE), k -> new long[1])[0]++;
            }
        }
        for (PaymentRecord p : paymentMapper.selectList(new QueryWrapper<PaymentRecord>()
                .select("id", "amount", "biz_type", "pay_time")
                .eq("status", 1).ge("pay_time", trendStart))) {
            if (p.getPayTime() == null) {
                continue;
            }
            String key = p.getPayTime().toLocalDate().format(DATE);
            BigDecimal signed = p.getBizType() != null && p.getBizType() == 3 ? p.getAmount().negate() : p.getAmount();
            revenueMap.merge(key, signed, BigDecimal::add);
        }
        List<TrendPoint> trend = new ArrayList<>();
        for (int i = TREND_DAYS - 1; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            String full = date.format(DATE);
            long[] oc = orderCounts.get(full);
            long[] uc = userCounts.get(full);
            BigDecimal rev = revenueMap.getOrDefault(full, BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
            trend.add(new TrendPoint(date.format(SHORT_DATE), full, oc == null ? 0L : oc[0], rev, uc == null ? 0L : uc[0]));
        }
        vo.setTrend(trend);

        // ---------- 分类分布 ----------
        List<NameValue> categoryDist = new ArrayList<>();
        for (Map<String, Object> row : orderMapper.selectCategoryStats()) {
            categoryDist.add(new NameValue(String.valueOf(getIgnoreCase(row, "name")), toLong(getIgnoreCase(row, "value"))));
        }
        vo.setCategoryDist(categoryDist);

        // ---------- 订单状态分布 ----------
        Map<Integer, Long> statusCounts = new HashMap<>();
        for (Map<String, Object> row : orderMapper.selectStatusCounts()) {
            Long code = toLong(getIgnoreCase(row, "code"));
            statusCounts.put(code.intValue(), toLong(getIgnoreCase(row, "cnt")));
        }
        List<NameValue> statusDist = new ArrayList<>();
        for (Map.Entry<Integer, String> entry : OrderStatus.all().entrySet()) {
            statusDist.add(new NameValue(entry.getValue(), statusCounts.getOrDefault(entry.getKey(), 0L)));
        }
        vo.setStatusDist(statusDist);

        // ---------- 热门排行（Redis ZSet） ----------
        vo.setHotRank(computerService.getHotRank(8));

        // ---------- 最新订单 ----------
        List<RentalOrder> recent = orderMapper.selectList(new QueryWrapper<RentalOrder>()
                .orderByDesc("create_time").orderByDesc("id").last("LIMIT 6"));
        List<OrderVO> recentOrders = orderService.toOrderVOs(recent, true);
        vo.setRecentOrders(recentOrders);

        vo.setGeneratedAt(now.format(DATE_TIME));
        return vo;
    }

    private Object getIgnoreCase(Map<String, Object> map, String key) {
        if (map == null) {
            return null;
        }
        if (map.containsKey(key)) {
            return map.get(key);
        }
        for (Map.Entry<String, Object> e : map.entrySet()) {
            if (e.getKey() != null && e.getKey().equalsIgnoreCase(key)) {
                return e.getValue();
            }
        }
        return null;
    }

    private long toLong(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    private long count(Long value) {
        return value == null ? 0L : value;
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
