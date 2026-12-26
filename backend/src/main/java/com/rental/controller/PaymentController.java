package com.rental.controller;

import com.rental.common.Result;
import com.rental.dto.PayDTO;
import com.rental.security.UserContext;
import com.rental.service.PaymentService;
import com.rental.vo.PayResultVO;
import com.rental.vo.PaymentVO;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Validated
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/{paymentNo}/pay")
    public Result<PayResultVO> pay(@PathVariable String paymentNo, @Valid @RequestBody PayDTO dto) {
        return Result.ok("支付成功", paymentService.pay(paymentNo, dto, UserContext.getUserId()));
    }

    @GetMapping("/{paymentNo}")
    public Result<PaymentVO> detail(@PathVariable String paymentNo) {
        return Result.ok(paymentService.getByPaymentNo(paymentNo, UserContext.getUserId()));
    }
}
