package com.rental.controller.admin;

import com.rental.security.AdminOnly;
import com.rental.common.PageResult;
import com.rental.common.Result;
import com.rental.dto.RejectDTO;
import com.rental.dto.SettleReturnDTO;
import com.rental.service.AdminOrderService;
import com.rental.service.OrderService;
import com.rental.vo.OrderDetailVO;
import com.rental.vo.OrderVO;
import com.rental.vo.ReturnResultVO;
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

@AdminOnly
@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
@Validated
public class AdminOrderController {

    private final AdminOrderService adminOrderService;
    private final OrderService orderService;

    @GetMapping
    public Result<PageResult<OrderVO>> list(@RequestParam(defaultValue = "1") long page,
                                            @RequestParam(defaultValue = "10") long size,
                                            @RequestParam(required = false) String orderNo,
                                            @RequestParam(required = false) Integer status,
                                            @RequestParam(required = false) String keyword) {
        return Result.ok(adminOrderService.pageAdmin(page, size, orderNo, status, keyword));
    }

    @GetMapping("/{id}")
    public Result<OrderDetailVO> detail(@PathVariable Long id) {
        return Result.ok(orderService.getDetailForAdmin(id));
    }

    @PostMapping("/{id}/approve")
    public Result<Void> approve(@PathVariable Long id) {
        adminOrderService.approve(id);
        return Result.ok("审核通过，订单已进入租赁中", null);
    }

    @PostMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable Long id, @Valid @RequestBody RejectDTO dto) {
        adminOrderService.reject(id, dto.getReason());
        return Result.ok("已拒绝该订单，租金与押金将原路退回", null);
    }

    @PostMapping("/{id}/settle-return")
    public Result<ReturnResultVO> settleReturn(@PathVariable Long id, @Valid @RequestBody SettleReturnDTO dto) {
        return Result.ok("归还验收完成，押金已按规则结算", adminOrderService.settleReturn(id, dto));
    }
}
