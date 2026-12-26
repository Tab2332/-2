package com.rental.controller;

import com.rental.common.PageResult;
import com.rental.common.Result;
import com.rental.dto.CreateOrderDTO;
import com.rental.dto.RenewDTO;
import com.rental.dto.ReviewDTO;
import com.rental.security.UserContext;
import com.rental.service.OrderService;
import com.rental.service.ReviewService;
import com.rental.vo.OrderDetailVO;
import com.rental.vo.OrderVO;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Validated
public class OrderController {

    private final OrderService orderService;
    private final ReviewService reviewService;

    @GetMapping("/submit-token")
    public Result<Map<String, Object>> submitToken() {
        return Result.ok(orderService.createSubmitToken());
    }

    @PostMapping
    public Result<Map<String, Object>> create(@Valid @RequestBody CreateOrderDTO dto) {
        return Result.ok("订单创建成功，请在 30 分钟内完成支付", orderService.createOrder(dto));
    }

    @GetMapping
    public Result<PageResult<OrderVO>> myOrders(@RequestParam(required = false) Integer status,
                                                @RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "10") long size) {
        return Result.ok(orderService.pageMyOrders(status, page, size));
    }

    @GetMapping("/{id}")
    public Result<OrderDetailVO> detail(@PathVariable Long id) {
        return Result.ok(orderService.getDetailForUser(id));
    }

    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        orderService.cancelOrder(id);
        return Result.ok("订单已取消", null);
    }

    @PostMapping("/{id}/renew")
    public Result<Map<String, Object>> renew(@PathVariable Long id, @Valid @RequestBody RenewDTO dto) {
        return Result.ok("续租支付单已生成", orderService.renewOrder(id, dto.getDays()));
    }

    @PostMapping("/{id}/return")
    public Result<Void> applyReturn(@PathVariable Long id) {
        orderService.applyReturn(id);
        return Result.ok("归还申请已提交，请将电脑寄回或送至门店，等待工作人员验收", null);
    }

    @PostMapping("/{id}/review")
    public Result<Void> review(@PathVariable Long id, @Valid @RequestBody ReviewDTO dto) {
        reviewService.addReview(id, dto);
        return Result.ok("评价发布成功，感谢你的反馈", null);
    }
}
