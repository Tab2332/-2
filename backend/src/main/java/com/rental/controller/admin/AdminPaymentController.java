package com.rental.controller.admin;

import com.rental.security.AdminOnly;
import com.rental.common.PageResult;
import com.rental.common.Result;
import com.rental.service.PaymentService;
import com.rental.vo.PaymentVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@AdminOnly
@RestController
@RequestMapping("/api/admin/payments")
@RequiredArgsConstructor
public class AdminPaymentController {

    private final PaymentService paymentService;

    @GetMapping
    public Result<PageResult<PaymentVO>> list(@RequestParam(defaultValue = "1") long page,
                                              @RequestParam(defaultValue = "10") long size,
                                              @RequestParam(required = false) String paymentNo,
                                              @RequestParam(required = false) String orderNo,
                                              @RequestParam(required = false) Integer bizType,
                                              @RequestParam(required = false) Integer status) {
        return Result.ok(paymentService.pageAdmin(page, size, paymentNo, orderNo, bizType, status));
    }
}
