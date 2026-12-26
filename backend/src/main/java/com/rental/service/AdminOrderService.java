package com.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rental.common.BizException;
import com.rental.common.Dicts;
import com.rental.common.OrderStatus;
import com.rental.common.PageResult;
import com.rental.common.TxUtils;
import com.rental.dto.SettleReturnDTO;
import com.rental.entity.RentalOrder;
import com.rental.entity.ReturnRecord;
import com.rental.mapper.ComputerMapper;
import com.rental.mapper.ComputerStockMapper;
import com.rental.mapper.RentalOrderMapper;
import com.rental.mapper.ReturnRecordMapper;
import com.rental.redis.CacheService;
import com.rental.redis.HotRankService;
import com.rental.redis.RedisKeys;
import com.rental.redis.StockRedisService;
import com.rental.security.LoginUser;
import com.rental.security.UserContext;
import com.rental.vo.OrderVO;
import com.rental.vo.ReturnResultVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * 订单服务（管理侧）：订单查询、审核通过/拒绝、归还验收结算
 */
@Service
@RequiredArgsConstructor
public class AdminOrderService {

    private static final BigDecimal OVERDUE_RATE = new BigDecimal("1.5");

    private final RentalOrderMapper orderMapper;
    private final ComputerStockMapper stockMapper;
    private final ComputerMapper computerMapper;
    private final ReturnRecordMapper returnRecordMapper;
    private final PaymentService paymentService;
    private final OrderService orderService;
    private final StockRedisService stockRedisService;
    private final HotRankService hotRankService;
    private final CacheService cacheService;

    public PageResult<OrderVO> pageAdmin(long page, long size, String orderNo, Integer status, String keyword) {
        QueryWrapper<RentalOrder> wrapper = new QueryWrapper<>();
        if (orderNo != null && !orderNo.trim().isEmpty()) {
            wrapper.like("order_no", orderNo.trim());
        }
        if (status != null) {
            wrapper.eq("status", status);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like("receiver_name", kw).or().like("receiver_phone", kw)
                    .or().like("computer_name", kw).or().like("order_no", kw));
        }
        wrapper.orderByDesc("create_time").orderByDesc("id");
        Page<RentalOrder> result = orderMapper.selectPage(new Page<>(page, Math.min(size, 100)), wrapper);
        List<OrderVO> records = orderService.toOrderVOs(result.getRecords(), true);
        return PageResult.of(records, result.getTotal(), page, size);
    }

    /**
     * 审核通过：待审核 -> 租赁中；占用库存从“预留”转为“已租出”，累计租赁次数 +1，并更新 Redis 热门排行榜
     * 下单时 available-1 只是预留，审核通过才把 rented+1（总库存 = 可用 + 已租出 + 预留 的不变量）；
     * 只在事务提交后才 ZINCRBY 热度和清缓存，避免事务回滚造成“榜单加了分、订单却没通过”
     */
    @Transactional(rollbackFor = Exception.class)
    public void approve(Long id) {
        RentalOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException("订单不存在");
        }
        if (order.getStatus() != OrderStatus.PENDING_REVIEW) {
            throw new BizException("仅待审核的订单可以审核通过");
        }
        LocalDateTime now = LocalDateTime.now();
        int updated = orderMapper.update(null, new UpdateWrapper<RentalOrder>()
                .eq("id", id).eq("status", OrderStatus.PENDING_REVIEW)
                .set("status", OrderStatus.RENTING)
                .set("approve_time", now)
                .set("update_time", now));
        if (updated == 0) {
            throw new BizException("订单状态已变化，请刷新后重试");
        }
        stockMapper.increaseRented(order.getComputerId());
        computerMapper.incrementRentCount(order.getComputerId());
        Long computerId = order.getComputerId();
        TxUtils.afterCommit(() -> {
            hotRankService.increment(computerId);
            cacheService.evict(RedisKeys.computerDetail(computerId), RedisKeys.COMPUTER_HOT, RedisKeys.STATS_DASHBOARD);
        });
    }

    /**
     * 审核拒绝：待审核 -> 已拒绝；全额退款并归还库存
     * 拒绝时用户已经付过款，所以既要生成全额退款流水（biz_type=3），也要把预留库存还回去
     */
    @Transactional(rollbackFor = Exception.class)
    public void reject(Long id, String reason) {
        RentalOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException("订单不存在");
        }
        if (order.getStatus() != OrderStatus.PENDING_REVIEW) {
            throw new BizException("仅待审核的订单可以拒绝");
        }
        LocalDateTime now = LocalDateTime.now();
        int updated = orderMapper.update(null, new UpdateWrapper<RentalOrder>()
                .eq("id", id).eq("status", OrderStatus.PENDING_REVIEW)
                .set("status", OrderStatus.REJECTED)
                .set("reject_reason", reason.trim())
                .set("cancel_time", now)
                .set("update_time", now));
        if (updated == 0) {
            throw new BizException("订单状态已变化，请刷新后重试");
        }
        paymentService.closePendingPayments(id, null, "订单已拒绝，支付关闭");
        paymentService.createRefund(order, order.getTotalAmount(), null, "审核未通过，全额退款");
        stockMapper.increaseAvailable(order.getComputerId());
        Long computerId = order.getComputerId();
        TxUtils.afterCommit(() -> {
            stockRedisService.reset(computerId);
            cacheService.evict(RedisKeys.STATS_DASHBOARD);
        });
    }

    /**
     * 归还验收结算：
     * 逾期费用 = 逾期天数 × 日租金 × 1.5；押金扣减 = 逾期费用 + 损坏赔偿；
     * 应退押金 = max(0, 押金 - 扣减)；扣减超过押金的部分记为需补缴金额。
     * 整个结算在同一事务里完成：条件更新订单 3→4、回填归还记录、库存 rented-1/available+1、
     * 应退押金 > 0 时生成退款流水；实际归还日期必须在 [起租日期, 今天] 之间；提交后再重置 Redis 库存并清理缓存
     */
    @Transactional(rollbackFor = Exception.class)
    public ReturnResultVO settleReturn(Long id, SettleReturnDTO dto) {
        RentalOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException("订单不存在");
        }
        if (order.getStatus() != OrderStatus.RETURNING) {
            throw new BizException("仅待归还的订单可以进行验收结算");
        }
        ReturnRecord record = returnRecordMapper.selectOne(new QueryWrapper<ReturnRecord>().eq("order_id", id));
        if (record == null) {
            throw new BizException("归还记录不存在，无法结算");
        }
        if (record.getStatus() != null && record.getStatus() == 1) {
            throw new BizException("该归还记录已完成验收");
        }
        LocalDate finishDate = dto.getActualReturnDate() == null ? LocalDate.now() : dto.getActualReturnDate();
        if (finishDate.isBefore(order.getStartDate())) {
            throw new BizException("实际归还日期不能早于起租日期");
        }
        if (finishDate.isAfter(LocalDate.now())) {
            throw new BizException("实际归还日期不能晚于今天");
        }
        int overdueDays = 0;
        if (finishDate.isAfter(order.getEndDate())) {
            overdueDays = (int) ChronoUnit.DAYS.between(order.getEndDate(), finishDate);
        }
        BigDecimal overdueFee = order.getDailyRent().multiply(OVERDUE_RATE)
                .multiply(BigDecimal.valueOf(overdueDays)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal damageFee = (dto.getDamageFee() == null ? BigDecimal.ZERO : dto.getDamageFee())
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal deductAmount = overdueFee.add(damageFee).setScale(2, RoundingMode.HALF_UP);
        BigDecimal deposit = order.getDepositAmount() == null ? BigDecimal.ZERO : order.getDepositAmount();
        BigDecimal refundAmount = deposit.subtract(deductAmount);
        BigDecimal extraFee = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        if (refundAmount.signum() < 0) {
            extraFee = refundAmount.negate().setScale(2, RoundingMode.HALF_UP);
            refundAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        } else {
            refundAmount = refundAmount.setScale(2, RoundingMode.HALF_UP);
        }

        LocalDateTime now = LocalDateTime.now();
        int updated = orderMapper.update(null, new UpdateWrapper<RentalOrder>()
                .eq("id", id).eq("status", OrderStatus.RETURNING)
                .set("status", OrderStatus.COMPLETED)
                .set("finish_time", now)
                .set("update_time", now));
        if (updated == 0) {
            throw new BizException("订单状态已变化，请刷新后重试");
        }

        record.setStatus(1);
        record.setFinishTime(now);
        record.setActualReturnDate(finishDate);
        record.setOverdueDays(overdueDays);
        record.setOverdueFee(overdueFee);
        record.setDamageFee(damageFee);
        record.setDeductAmount(deductAmount);
        record.setRefundAmount(refundAmount);
        record.setExtraFee(extraFee);
        record.setInspectNote(trimToNull(dto.getInspectNote()));
        LoginUser admin = UserContext.get();
        String inspector = "管理员";
        if (admin != null) {
            inspector = (admin.getNickname() != null && !admin.getNickname().trim().isEmpty()) ? admin.getNickname() : admin.getUsername();
        }
        record.setInspector(inspector);
        returnRecordMapper.updateById(record);

        stockMapper.returnOne(order.getComputerId());
        if (refundAmount.signum() > 0) {
            StringBuilder remark = new StringBuilder("归还验收完成，退还押金");
            if (deductAmount.signum() > 0) {
                remark.append("（已扣逾期费 ").append(overdueFee).append(" 元、损坏赔偿 ").append(damageFee).append(" 元）");
            }
            paymentService.createRefund(order, refundAmount, null, remark.toString());
        }
        Long computerId = order.getComputerId();
        TxUtils.afterCommit(() -> {
            stockRedisService.reset(computerId);
            cacheService.evict(RedisKeys.computerDetail(computerId), RedisKeys.STATS_DASHBOARD);
        });

        ReturnResultVO result = new ReturnResultVO();
        result.setOrderId(order.getId());
        result.setOrderNo(order.getOrderNo());
        result.setOverdueDays(overdueDays);
        result.setOverdueFee(overdueFee);
        result.setDamageFee(damageFee);
        result.setDeductAmount(deductAmount);
        result.setRefundAmount(refundAmount);
        result.setExtraFee(extraFee);
        return result;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
