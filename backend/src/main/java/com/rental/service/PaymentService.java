package com.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rental.common.BizException;
import com.rental.common.Dicts;
import com.rental.common.OrderStatus;
import com.rental.common.PageResult;
import com.rental.common.TxUtils;
import com.rental.dto.PayDTO;
import com.rental.entity.PaymentRecord;
import com.rental.entity.RentalOrder;
import com.rental.entity.SysUser;
import com.rental.mapper.PaymentRecordMapper;
import com.rental.mapper.RentalOrderMapper;
import com.rental.mapper.SysUserMapper;
import com.rental.redis.CacheService;
import com.rental.redis.RedisKeys;
import com.rental.vo.PayResultVO;
import com.rental.vo.PaymentVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 支付服务（模拟第三方支付网关）：
 * - 下单时生成待支付记录；
 * - 支付时校验支付单与订单状态，并通过条件更新保证同一支付单只成功一次；
 * - 续租支付成功后自动顺延租期；取消/拒绝/归还结算时写入退款记录。
 */
@Service
@RequiredArgsConstructor
public class PaymentService {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final PaymentRecordMapper paymentMapper;
    private final RentalOrderMapper orderMapper;
    private final SysUserMapper userMapper;
    private final CacheService cacheService;

    @Value("${rental.order.pay-timeout-minutes:30}")
    private long payTimeoutMinutes;

    public String nextPaymentNo() {
        String day = LocalDate.now().format(DAY);
        long seq = cacheService.incrementSeq(RedisKeys.seqPayment(day), Duration.ofDays(2));
        int random = ThreadLocalRandom.current().nextInt(100, 1000);
        return "PAY" + day + String.format("%05d", seq) + random;
    }

    /**
     * 创建待支付记录（由下单、续租流程在事务内调用）
     */
    public PaymentRecord createPendingPayment(RentalOrder order, int bizType, BigDecimal amount, String remark, int extendDays) {
        LocalDateTime now = LocalDateTime.now();
        PaymentRecord p = new PaymentRecord();
        p.setPaymentNo(nextPaymentNo());
        p.setOrderId(order.getId());
        p.setOrderNo(order.getOrderNo());
        p.setUserId(order.getUserId());
        p.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
        p.setBizType(bizType);
        p.setStatus(Dicts.PAY_STATUS_PENDING);
        p.setExtendDays(extendDays);
        p.setRemark(remark);
        p.setCreateTime(now);
        paymentMapper.insert(p);
        return p;
    }

    /**
     * 写入一条已完成的模拟退款记录
     */
    public PaymentRecord createRefund(RentalOrder order, BigDecimal amount, String payType, String remark) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }
        LocalDateTime now = LocalDateTime.now();
        PaymentRecord p = new PaymentRecord();
        p.setPaymentNo(nextPaymentNo());
        p.setOrderId(order.getId());
        p.setOrderNo(order.getOrderNo());
        p.setUserId(order.getUserId());
        p.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
        p.setBizType(Dicts.PAY_BIZ_REFUND);
        p.setPayType(payType == null ? "REFUND" : payType);
        p.setStatus(Dicts.PAY_STATUS_SUCCESS);
        p.setTradeNo("SIMRF" + System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(100, 999));
        p.setExtendDays(0);
        p.setRemark(remark);
        p.setCreateTime(now);
        p.setPayTime(now);
        paymentMapper.insert(p);
        return p;
    }

    /**
     * 关闭订单下所有待支付记录
     */
    public void closePendingPayments(Long orderId, Integer bizType, String remark) {
        UpdateWrapper<PaymentRecord> wrapper = new UpdateWrapper<PaymentRecord>()
                .eq("order_id", orderId)
                .eq("status", Dicts.PAY_STATUS_PENDING)
                .set("status", Dicts.PAY_STATUS_CLOSED);
        if (bizType != null) {
            wrapper.eq("biz_type", bizType);
        }
        if (remark != null) {
            wrapper.set("remark", remark);
        }
        paymentMapper.update(null, wrapper);
    }

    /**
     * 模拟支付：ALIPAY / WECHAT 均直接支付成功
     * 并发安全靠两处“条件更新”：支付单要求 status 仍为待支付才更新为成功（同一支付单只能成功一次），
     * 订单要求 status 仍为旧状态才流转（与取消/超时任务互斥）；任一步影响行数为 0 就抛异常让整个事务回滚。
     * 首付校验 30 分钟支付时限；续租在支付时再次校验订单未逾期，支付成功后顺延 end_date
     */
    @Transactional(rollbackFor = Exception.class)
    public PayResultVO pay(String paymentNo, PayDTO dto, Long userId) {
        PaymentRecord payment = paymentMapper.selectOne(new QueryWrapper<PaymentRecord>().eq("payment_no", paymentNo));
        if (payment == null) {
            throw new BizException("支付单不存在");
        }
        if (!payment.getUserId().equals(userId)) {
            throw new BizException(403, "无权操作该支付单");
        }
        if (payment.getStatus() == null || payment.getStatus() != Dicts.PAY_STATUS_PENDING) {
            throw new BizException("该支付单已处理，请刷新页面");
        }
        RentalOrder order = orderMapper.selectById(payment.getOrderId());
        if (order == null) {
            throw new BizException("关联订单不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        String tradeNo = "SIM" + System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(100, 999);

        if (payment.getBizType() == Dicts.PAY_BIZ_ORDER) {
            if (order.getStatus() != OrderStatus.PENDING_PAY) {
                throw new BizException("订单状态已变化，无法支付");
            }
            if (order.getCreateTime() != null && order.getCreateTime().plusMinutes(payTimeoutMinutes).isBefore(now)) {
                throw new BizException("订单已超过 " + payTimeoutMinutes + " 分钟支付时限，系统即将自动取消，请重新下单");
            }
            int payUpdated = paymentMapper.update(null, new UpdateWrapper<PaymentRecord>()
                    .eq("id", payment.getId()).eq("status", Dicts.PAY_STATUS_PENDING)
                    .set("status", Dicts.PAY_STATUS_SUCCESS)
                    .set("pay_type", dto.getPayType())
                    .set("pay_time", now)
                    .set("trade_no", tradeNo));
            if (payUpdated == 0) {
                throw new BizException("该支付单已处理，请刷新页面");
            }
            int orderUpdated = orderMapper.update(null, new UpdateWrapper<RentalOrder>()
                    .eq("id", order.getId()).eq("status", OrderStatus.PENDING_PAY)
                    .set("status", OrderStatus.PENDING_REVIEW)
                    .set("pay_time", now)
                    .set("update_time", now));
            if (orderUpdated == 0) {
                throw new BizException("订单状态已变化，无法支付");
            }
            order.setStatus(OrderStatus.PENDING_REVIEW);
            order.setPayTime(now);
        } else if (payment.getBizType() == Dicts.PAY_BIZ_RENEW) {
            if (order.getStatus() != OrderStatus.RENTING) {
                throw new BizException("订单当前状态无法续租支付");
            }
            if (order.getEndDate() != null && LocalDate.now().isAfter(order.getEndDate())) {
                // 续租申请之后订单到期才完成支付时，不再顺延租期，避免"逾期后从旧应还日续算"造成语义混乱
                throw new BizException("订单已逾期，无法完成续租支付，请尽快申请归还");
            }
            int extendDays = payment.getExtendDays() == null ? 0 : payment.getExtendDays();
            if (extendDays <= 0) {
                throw new BizException("续租信息异常，请重新申请续租");
            }
            int payUpdated = paymentMapper.update(null, new UpdateWrapper<PaymentRecord>()
                    .eq("id", payment.getId()).eq("status", Dicts.PAY_STATUS_PENDING)
                    .set("status", Dicts.PAY_STATUS_SUCCESS)
                    .set("pay_type", dto.getPayType())
                    .set("pay_time", now)
                    .set("trade_no", tradeNo));
            if (payUpdated == 0) {
                throw new BizException("该支付单已处理，请刷新页面");
            }
            LocalDate newEndDate = order.getEndDate().plusDays(extendDays);
            BigDecimal newRenewAmount = (order.getRenewAmount() == null ? BigDecimal.ZERO : order.getRenewAmount())
                    .add(payment.getAmount());
            int newRenewCount = (order.getRenewCount() == null ? 0 : order.getRenewCount()) + 1;
            int orderUpdated = orderMapper.update(null, new UpdateWrapper<RentalOrder>()
                    .eq("id", order.getId()).eq("status", OrderStatus.RENTING)
                    .set("end_date", newEndDate)
                    .set("renew_amount", newRenewAmount)
                    .set("renew_count", newRenewCount)
                    .set("update_time", now));
            if (orderUpdated == 0) {
                throw new BizException("订单状态已变化，无法续租");
            }
            order.setEndDate(newEndDate);
            order.setRenewAmount(newRenewAmount);
            order.setRenewCount(newRenewCount);
        } else {
            throw new BizException("该支付单无需支付");
        }

        TxUtils.afterCommit(() -> cacheService.evict(RedisKeys.STATS_DASHBOARD));

        PayResultVO vo = new PayResultVO();
        vo.setPaymentNo(payment.getPaymentNo());
        vo.setOrderId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setAmount(payment.getAmount());
        vo.setBizType(payment.getBizType());
        vo.setOrderStatus(order.getStatus());
        vo.setOrderStatusText(OrderStatus.label(order.getStatus()));
        vo.setPaidTime(now);
        return vo;
    }

    public PaymentVO getByPaymentNo(String paymentNo, Long userId) {
        PaymentRecord payment = paymentMapper.selectOne(new QueryWrapper<PaymentRecord>().eq("payment_no", paymentNo));
        if (payment == null) {
            throw new BizException("支付单不存在");
        }
        if (!payment.getUserId().equals(userId)) {
            throw new BizException(403, "无权查看该支付单");
        }
        return toVO(payment, userMapper.selectById(payment.getUserId()));
    }

    public List<PaymentVO> listByOrderId(Long orderId) {
        List<PaymentRecord> records = paymentMapper.selectList(new QueryWrapper<PaymentRecord>()
                .eq("order_id", orderId).orderByAsc("create_time").orderByAsc("id"));
        List<PaymentVO> list = new ArrayList<>();
        for (PaymentRecord p : records) {
            list.add(toVO(p, null));
        }
        return list;
    }

    // ==================== 管理端 ====================

    public PageResult<PaymentVO> pageAdmin(long page, long size, String paymentNo, String orderNo, Integer bizType, Integer status) {
        QueryWrapper<PaymentRecord> wrapper = new QueryWrapper<>();
        if (paymentNo != null && !paymentNo.trim().isEmpty()) {
            wrapper.like("payment_no", paymentNo.trim());
        }
        if (orderNo != null && !orderNo.trim().isEmpty()) {
            wrapper.like("order_no", orderNo.trim());
        }
        if (bizType != null) {
            wrapper.eq("biz_type", bizType);
        }
        if (status != null) {
            wrapper.eq("status", status);
        }
        wrapper.orderByDesc("create_time").orderByDesc("id");
        Page<PaymentRecord> result = paymentMapper.selectPage(new Page<>(page, Math.min(size, 100)), wrapper);
        List<PaymentRecord> records = result.getRecords();
        Map<Long, SysUser> userMap = new HashMap<>();
        Set<Long> userIds = records.stream().map(PaymentRecord::getUserId).collect(Collectors.toSet());
        if (!userIds.isEmpty()) {
            for (SysUser u : userMapper.selectBatchIds(userIds)) {
                userMap.put(u.getId(), u);
            }
        }
        List<PaymentVO> vos = new ArrayList<>();
        for (PaymentRecord p : records) {
            vos.add(toVO(p, userMap.get(p.getUserId())));
        }
        return PageResult.of(vos, result.getTotal(), page, size);
    }

    private PaymentVO toVO(PaymentRecord p, SysUser user) {
        PaymentVO vo = new PaymentVO();
        BeanUtils.copyProperties(p, vo);
        vo.setBizTypeText(Dicts.payBizLabel(p.getBizType()));
        vo.setStatusText(Dicts.payStatusLabel(p.getStatus()));
        vo.setPayTypeText(Dicts.payTypeLabel(p.getPayType()));
        if (user != null) {
            vo.setUsername(user.getUsername());
            vo.setNickname(user.getNickname());
        }
        return vo;
    }
}
