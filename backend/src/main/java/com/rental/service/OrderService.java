package com.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rental.common.BizException;
import com.rental.common.Dicts;
import com.rental.common.OrderStatus;
import com.rental.common.PageResult;
import com.rental.common.TxUtils;
import com.rental.dto.CreateOrderDTO;
import com.rental.entity.Computer;
import com.rental.entity.PaymentRecord;
import com.rental.entity.RentalOrder;
import com.rental.entity.ReturnRecord;
import com.rental.entity.Review;
import com.rental.entity.SysUser;
import com.rental.mapper.ComputerMapper;
import com.rental.mapper.ComputerStockMapper;
import com.rental.mapper.PaymentRecordMapper;
import com.rental.mapper.RentalOrderMapper;
import com.rental.mapper.ReturnRecordMapper;
import com.rental.mapper.ReviewMapper;
import com.rental.mapper.SysUserMapper;
import com.rental.redis.CacheService;
import com.rental.redis.DistributedLock;
import com.rental.redis.RedisKeys;
import com.rental.redis.StockRedisService;
import com.rental.vo.OrderDetailVO;
import com.rental.vo.OrderVO;
import com.rental.vo.ReviewVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 订单服务（用户侧）：下单、查询、取消、续租、申请归还。
 * 下单使用 防重令牌 + 分布式锁 + Redis Lua 原子扣减 + 数据库条件更新 四层保护防止超租和重复下单。
 */
@Service
@RequiredArgsConstructor
public class OrderService {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyyMMdd");

    /**
     * 防重令牌的“校验并删除”必须原子：用 Lua 判断令牌存在且属于当前用户后立刻删除，
     * 同一个令牌只能成功提交一次，重复点击/网络重试/重放都会被拒绝（第一层防超卖）
     */
    private static final DefaultRedisScript<Long> SUBMIT_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then redis.call('del', KEYS[1]) return 1 else return 0 end",
            Long.class);

    private final RentalOrderMapper orderMapper;
    private final ComputerMapper computerMapper;
    private final ComputerStockMapper stockMapper;
    private final PaymentRecordMapper paymentMapper;
    private final ReturnRecordMapper returnRecordMapper;
    private final ReviewMapper reviewMapper;
    private final SysUserMapper userMapper;
    private final PaymentService paymentService;
    private final StockRedisService stockRedisService;
    private final DistributedLock distributedLock;
    private final CacheService cacheService;
    private final StringRedisTemplate redis;
    private final TransactionTemplate transactionTemplate;

    @Value("${rental.order.pay-timeout-minutes:30}")
    private long payTimeoutMinutes;

    public String nextOrderNo() {
        String day = LocalDate.now().format(DAY);
        long seq = cacheService.incrementSeq(RedisKeys.seqOrder(day), Duration.ofDays(2));
        int random = ThreadLocalRandom.current().nextInt(100, 1000);
        return "RO" + day + String.format("%05d", seq) + random;
    }

    /**
     * 获取一次性下单令牌，10 分钟内有效，提交订单时原子校验并删除，防止重复点击/重复提交
     */
    public Map<String, Object> createSubmitToken() {
        String token = UUID.randomUUID().toString().replace("-", "");
        redis.opsForValue().set(RedisKeys.orderSubmit(token), String.valueOf(com.rental.security.UserContext.getUserId()),
                Duration.ofMinutes(10));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", token);
        result.put("expireSeconds", 600);
        return result;
    }

    private void consumeSubmitToken(String token, Long userId) {
        Long ok = redis.execute(SUBMIT_SCRIPT, Collections.singletonList(RedisKeys.orderSubmit(token)), String.valueOf(userId));
        if (ok == null || ok != 1L) {
            throw new BizException("请勿重复提交订单，请刷新页面后重试");
        }
    }

    /**
     * 创建订单（不直接加 @Transactional：Redis 扣减与数据库事务需要精细的补偿控制）
     * 防超卖四层防护按顺序执行：
     * ① 防重令牌 consumeSubmitToken（一次性，防重复提交）
     * ② 按电脑维度的分布式锁（同一台电脑的下单串行化）
     * ③ Redis Lua 原子扣减库存（第一道库存闸门，内存中挡掉大多数无效请求）
     * ④ 数据库事务内 available >= 1 条件更新 + 写订单 + 写待支付流水（最终兜底）
     * 任何一步失败都要回补 Redis 库存（restore）并在 finally 中释放锁
     */
    public Map<String, Object> createOrder(CreateOrderDTO dto) {
        Long userId = com.rental.security.UserContext.getUserId();
        LocalDate today = LocalDate.now();
        if (dto.getStartDate().isBefore(today)) {
            throw new BizException("起租日期不能早于今天");
        }
        if (dto.getStartDate().isAfter(today.plusDays(90))) {
            throw new BizException("起租日期最多可选择 90 天以内");
        }
        Computer computer = computerMapper.selectById(dto.getComputerId());
        if (computer == null || computer.getStatus() == null || computer.getStatus() != 1) {
            throw new BizException("该电脑不存在或已下架");
        }

        consumeSubmitToken(dto.getSubmitToken(), userId);

        int days = dto.getDays();
        LocalDate endDate = dto.getStartDate().plusDays(days);
        BigDecimal rentAmount = computer.getDailyRent().multiply(BigDecimal.valueOf(days)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal depositAmount = (computer.getDeposit() == null ? BigDecimal.ZERO : computer.getDeposit())
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = rentAmount.add(depositAmount).setScale(2, RoundingMode.HALF_UP);

        String lockKey = RedisKeys.stockLock(computer.getId());
        String lockToken = distributedLock.tryLock(lockKey, 3000, 8000);
        if (lockToken == null) {
            throw new BizException("当前租机人数较多，请稍后再试");
        }
        RentalOrder order;
        try {
            long remain = stockRedisService.deduct(computer.getId(), 1);
            if (remain < 0) {
                throw new BizException("该型号当前可租库存不足，请选择其他电脑或稍后再试");
            }
            try {
                order = transactionTemplate.execute(status -> {
                    // 数据库兜底：条件更新 available >= 1，影响行数为 0 说明已被抢完，抛异常回滚整个事务
                    int updated = stockMapper.decreaseAvailable(computer.getId());
                    if (updated == 0) {
                        throw new BizException("该型号当前可租库存不足，请选择其他电脑或稍后再试");
                    }
                    LocalDateTime now = LocalDateTime.now();
                    RentalOrder o = new RentalOrder();
                    o.setOrderNo(nextOrderNo());
                    o.setUserId(userId);
                    o.setComputerId(computer.getId());
                    o.setComputerName(computer.getName());
                    o.setComputerImage(computer.getImage());
                    o.setDailyRent(computer.getDailyRent());
                    o.setDeposit(depositAmount);
                    o.setDays(days);
                    o.setStartDate(dto.getStartDate());
                    o.setEndDate(endDate);
                    o.setRentAmount(rentAmount);
                    o.setDepositAmount(depositAmount);
                    o.setTotalAmount(totalAmount);
                    o.setRenewAmount(BigDecimal.ZERO);
                    o.setRenewCount(0);
                    o.setReceiverName(dto.getReceiverName().trim());
                    o.setReceiverPhone(dto.getReceiverPhone().trim());
                    o.setReceiverAddress(dto.getReceiverAddress().trim());
                    o.setRemark(trimToNull(dto.getRemark()));
                    o.setStatus(OrderStatus.PENDING_PAY);
                    o.setCreateTime(now);
                    o.setUpdateTime(now);
                    orderMapper.insert(o);
                    paymentService.createPendingPayment(o, Dicts.PAY_BIZ_ORDER, totalAmount, "订单租金及押金", 0);
                    return o;
                });
            } catch (RuntimeException e) {
                // 数据库事务失败/回滚，归还 Redis 中已扣减的库存
                stockRedisService.restore(computer.getId(), 1);
                throw e;
            }
        } finally {
            distributedLock.unlock(lockKey, lockToken);
        }
        if (order == null) {
            throw new BizException("下单失败，请稍后重试");
        }
        cacheService.evict(RedisKeys.STATS_DASHBOARD);

        PaymentRecord pending = paymentMapper.selectOne(new QueryWrapper<PaymentRecord>()
                .eq("order_id", order.getId()).eq("biz_type", Dicts.PAY_BIZ_ORDER).orderByDesc("id").last("LIMIT 1"));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("orderId", order.getId());
        result.put("orderNo", order.getOrderNo());
        result.put("paymentNo", pending == null ? null : pending.getPaymentNo());
        result.put("totalAmount", order.getTotalAmount());
        result.put("rentAmount", order.getRentAmount());
        result.put("depositAmount", order.getDepositAmount());
        result.put("endDate", order.getEndDate());
        result.put("expireTime", order.getCreateTime().plusMinutes(payTimeoutMinutes));
        return result;
    }

    public PageResult<OrderVO> pageMyOrders(Integer status, long page, long size) {
        Long userId = com.rental.security.UserContext.getUserId();
        QueryWrapper<RentalOrder> wrapper = new QueryWrapper<RentalOrder>().eq("user_id", userId);
        if (status != null) {
            wrapper.eq("status", status);
        }
        wrapper.orderByDesc("create_time").orderByDesc("id");
        Page<RentalOrder> result = orderMapper.selectPage(new Page<>(page, Math.min(size, 50)), wrapper);
        return PageResult.of(toOrderVOs(result.getRecords(), false), result.getTotal(), page, size);
    }

    public OrderDetailVO getDetailForUser(Long id) {
        Long userId = com.rental.security.UserContext.getUserId();
        RentalOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException("订单不存在");
        }
        if (!order.getUserId().equals(userId)) {
            throw new BizException(403, "无权查看该订单");
        }
        return buildDetail(order);
    }

    public OrderDetailVO getDetailForAdmin(Long id) {
        RentalOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException("订单不存在");
        }
        return buildDetail(order);
    }

    public OrderDetailVO buildDetail(RentalOrder order) {
        OrderVO base = toOrderVOs(Collections.singletonList(order), true).get(0);
        OrderDetailVO vo = new OrderDetailVO();
        BeanUtils.copyProperties(base, vo);
        vo.setPayments(paymentService.listByOrderId(order.getId()));
        vo.setReturnRecord(returnRecordMapper.selectOne(new QueryWrapper<ReturnRecord>().eq("order_id", order.getId())));
        Review review = reviewMapper.selectOne(new QueryWrapper<Review>().eq("order_id", order.getId()));
        if (review != null) {
            ReviewVO rvo = new ReviewVO();
            BeanUtils.copyProperties(review, rvo);
            SysUser u = userMapper.selectById(review.getUserId());
            if (u != null) {
                rvo.setUsername(u.getUsername());
                rvo.setNickname(u.getNickname());
                rvo.setAvatar(u.getAvatar());
            }
            vo.setReview(rvo);
        }
        return vo;
    }

    /**
     * 批量组装订单 VO：补充状态文案、待支付单、是否已评价、逾期天数、下单用户
     */
    public List<OrderVO> toOrderVOs(List<RentalOrder> orders, boolean withUser) {
        List<OrderVO> list = new ArrayList<>();
        if (orders == null || orders.isEmpty()) {
            return list;
        }
        List<Long> orderIds = orders.stream().map(RentalOrder::getId).collect(Collectors.toList());

        Map<Long, PaymentRecord> pendingMap = new HashMap<>();
        List<PaymentRecord> pendings = paymentMapper.selectList(new QueryWrapper<PaymentRecord>()
                .in("order_id", orderIds).eq("status", Dicts.PAY_STATUS_PENDING).orderByAsc("id"));
        for (PaymentRecord p : pendings) {
            pendingMap.put(p.getOrderId(), p);
        }

        Set<Long> reviewedOrderIds = new HashSet<>();
        List<Review> reviews = reviewMapper.selectList(new QueryWrapper<Review>().in("order_id", orderIds).select("order_id"));
        for (Review r : reviews) {
            reviewedOrderIds.add(r.getOrderId());
        }

        Map<Long, SysUser> userMap = new HashMap<>();
        if (withUser) {
            Set<Long> userIds = orders.stream().map(RentalOrder::getUserId).collect(Collectors.toSet());
            for (SysUser u : userMapper.selectBatchIds(userIds)) {
                userMap.put(u.getId(), u);
            }
        }

        for (RentalOrder order : orders) {
            OrderVO vo = new OrderVO();
            BeanUtils.copyProperties(order, vo);
            vo.setStatusText(OrderStatus.label(order.getStatus()));
            PaymentRecord pending = pendingMap.get(order.getId());
            if (pending != null) {
                vo.setPendingPaymentNo(pending.getPaymentNo());
                vo.setPendingPaymentAmount(pending.getAmount());
                vo.setPendingPaymentBizType(pending.getBizType());
                vo.setPendingPaymentDays(pending.getExtendDays());
            }
            vo.setReviewed(reviewedOrderIds.contains(order.getId()));
            vo.setOverdueDays(computeOverdueDays(order));
            if (withUser) {
                SysUser u = userMap.get(order.getUserId());
                if (u != null) {
                    vo.setUsername(u.getUsername());
                    vo.setNickname(u.getNickname());
                }
            }
            list.add(vo);
        }
        return list;
    }

    private int computeOverdueDays(RentalOrder order) {
        Integer status = order.getStatus();
        if (status == null || (status != OrderStatus.RENTING && status != OrderStatus.RETURNING)) {
            return 0;
        }
        LocalDate today = LocalDate.now();
        if (today.isAfter(order.getEndDate())) {
            return (int) ChronoUnit.DAYS.between(order.getEndDate(), today);
        }
        return 0;
    }

    /**
     * 用户取消订单：待支付直接取消；待审核订单取消后全额退款；两种情况都归还库存
     * 状态流转用“带旧状态条件的 UPDATE”（乐观锁思想）：与支付恰好并发时，只有一方能更新成功，
     * 另一方影响行数为 0 直接回滚，不会出现“已支付的订单被取消”；Redis 库存重置放在事务提交后执行
     */
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long id) {
        Long userId = com.rental.security.UserContext.getUserId();
        RentalOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException("订单不存在");
        }
        if (!order.getUserId().equals(userId)) {
            throw new BizException(403, "无权操作该订单");
        }
        int status = order.getStatus();
        if (status != OrderStatus.PENDING_PAY && status != OrderStatus.PENDING_REVIEW) {
            throw new BizException("当前订单状态不可取消，如需提前终止租赁请在租赁中申请归还");
        }
        LocalDateTime now = LocalDateTime.now();
        int updated = orderMapper.update(null, new UpdateWrapper<RentalOrder>()
                .eq("id", id).eq("status", status)
                .set("status", OrderStatus.CANCELLED)
                .set("cancel_reason", "用户主动取消订单")
                .set("cancel_time", now)
                .set("update_time", now));
        if (updated == 0) {
            throw new BizException("订单状态已变化，请刷新后重试");
        }
        paymentService.closePendingPayments(id, null, "订单已取消，支付关闭");
        if (status == OrderStatus.PENDING_REVIEW) {
            paymentService.createRefund(order, order.getTotalAmount(), null, "订单取消，全额退款");
        }
        stockMapper.increaseAvailable(order.getComputerId());
        Long computerId = order.getComputerId();
        TxUtils.afterCommit(() -> {
            stockRedisService.reset(computerId);
            cacheService.evict(RedisKeys.STATS_DASHBOARD);
        });
    }

    /**
     * 申请续租：生成续租支付单，支付成功后由 PaymentService 顺延租期
     * 续租不直接改日期：先生成 biz_type=2 的支付单并关闭旧的待支付续租单，支付成功才顺延 end_date；
     * 未支付前订单不变，续租和首付复用同一套支付流水与支付页
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> renewOrder(Long id, Integer days) {
        Long userId = com.rental.security.UserContext.getUserId();
        RentalOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException("订单不存在");
        }
        if (!order.getUserId().equals(userId)) {
            throw new BizException(403, "无权操作该订单");
        }
        if (order.getStatus() != OrderStatus.RENTING) {
            throw new BizException("仅租赁中的订单可以申请续租");
        }
        if (LocalDate.now().isAfter(order.getEndDate())) {
            throw new BizException("订单已逾期，请尽快申请归还，暂不支持续租");
        }
        BigDecimal amount = order.getDailyRent().multiply(BigDecimal.valueOf(days)).setScale(2, RoundingMode.HALF_UP);
        paymentService.closePendingPayments(id, Dicts.PAY_BIZ_RENEW, "续租支付单已失效");
        PaymentRecord payment = paymentService.createPendingPayment(order, Dicts.PAY_BIZ_RENEW, amount, "续租 " + days + " 天", days);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("paymentNo", payment.getPaymentNo());
        result.put("amount", amount);
        result.put("days", days);
        result.put("currentEndDate", order.getEndDate());
        result.put("previewEndDate", order.getEndDate().plusDays(days));
        return result;
    }

    /**
     * 用户申请归还：订单进入待归还状态，等待管理员验收结算
     */
    @Transactional(rollbackFor = Exception.class)
    public void applyReturn(Long id) {
        Long userId = com.rental.security.UserContext.getUserId();
        RentalOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException("订单不存在");
        }
        if (!order.getUserId().equals(userId)) {
            throw new BizException(403, "无权操作该订单");
        }
        if (order.getStatus() != OrderStatus.RENTING) {
            throw new BizException("仅租赁中的订单可以申请归还");
        }
        LocalDateTime now = LocalDateTime.now();
        int updated = orderMapper.update(null, new UpdateWrapper<RentalOrder>()
                .eq("id", id).eq("status", OrderStatus.RENTING)
                .set("status", OrderStatus.RETURNING)
                .set("return_apply_time", now)
                .set("update_time", now));
        if (updated == 0) {
            throw new BizException("订单状态已变化，请刷新后重试");
        }
        ReturnRecord record = new ReturnRecord();
        record.setOrderId(order.getId());
        record.setOrderNo(order.getOrderNo());
        record.setUserId(order.getUserId());
        record.setComputerId(order.getComputerId());
        record.setComputerName(order.getComputerName());
        record.setApplyTime(now);
        record.setOverdueDays(0);
        record.setOverdueFee(BigDecimal.ZERO);
        record.setDamageFee(BigDecimal.ZERO);
        record.setDeductAmount(BigDecimal.ZERO);
        record.setRefundAmount(BigDecimal.ZERO);
        record.setExtraFee(BigDecimal.ZERO);
        record.setStatus(0);
        record.setCreateTime(now);
        returnRecordMapper.insert(record);
        paymentService.closePendingPayments(id, Dicts.PAY_BIZ_RENEW, "已申请归还，续租支付关闭");
        TxUtils.afterCommit(() -> cacheService.evict(RedisKeys.STATS_DASHBOARD));
    }

    /**
     * 超时未支付自动取消（由定时任务调用）
     * 幂等：只有把 status 从 0 条件更新为 5 的那一次返回 true 并回补库存；多实例同时扫到同一订单也只会执行一次
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean cancelTimeoutOrder(Long orderId) {
        RentalOrder order = orderMapper.selectById(orderId);
        if (order == null || order.getStatus() != OrderStatus.PENDING_PAY) {
            return false;
        }
        LocalDateTime now = LocalDateTime.now();
        int updated = orderMapper.update(null, new UpdateWrapper<RentalOrder>()
                .eq("id", orderId).eq("status", OrderStatus.PENDING_PAY)
                .set("status", OrderStatus.CANCELLED)
                .set("cancel_reason", "超时未支付，系统自动取消")
                .set("cancel_time", now)
                .set("update_time", now));
        if (updated == 0) {
            return false;
        }
        paymentService.closePendingPayments(orderId, null, "订单超时未支付，支付关闭");
        stockMapper.increaseAvailable(order.getComputerId());
        Long computerId = order.getComputerId();
        TxUtils.afterCommit(() -> {
            stockRedisService.reset(computerId);
            cacheService.evict(RedisKeys.STATS_DASHBOARD);
        });
        return true;
    }

    public long getPayTimeoutMinutes() {
        return payTimeoutMinutes;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
