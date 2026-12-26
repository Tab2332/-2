package com.rental.task;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.rental.common.OrderStatus;
import com.rental.entity.RentalOrder;
import com.rental.mapper.RentalOrderMapper;
import com.rental.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 定时任务：每分钟扫描一次超过支付时限仍未支付的订单并自动取消，释放库存
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderTimeoutTask {

    private final RentalOrderMapper orderMapper;
    private final OrderService orderService;

    @Value("${rental.order.pay-timeout-minutes:30}")
    private long payTimeoutMinutes;

    /**
     * 每分钟扫描一次超时未支付订单，逐笔调用带事务的取消方法
     * 每笔订单独立事务，一笔失败不影响其他订单；取消逻辑带状态条件更新，天然幂等，
     * 多实例部署时同时扫到同一订单也只会成功取消一次
     */
    @Scheduled(initialDelay = 30000, fixedDelay = 60000)
    public void cancelTimeoutOrders() {
        LocalDateTime deadline = LocalDateTime.now().minusMinutes(payTimeoutMinutes);
        List<RentalOrder> orders = orderMapper.selectList(new QueryWrapper<RentalOrder>()
                .eq("status", OrderStatus.PENDING_PAY)
                .lt("create_time", deadline)
                .last("LIMIT 100"));
        for (RentalOrder order : orders) {
            try {
                if (orderService.cancelTimeoutOrder(order.getId())) {
                    log.info("订单 {} 超过 {} 分钟未支付，已自动取消并释放库存", order.getOrderNo(), payTimeoutMinutes);
                }
            } catch (Exception e) {
                log.warn("自动取消超时订单 {} 失败: {}", order.getOrderNo(), e.getMessage());
            }
        }
    }
}
