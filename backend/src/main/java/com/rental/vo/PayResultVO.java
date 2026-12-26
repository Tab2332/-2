package com.rental.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class PayResultVO {

    private String paymentNo;
    private Long orderId;
    private String orderNo;
    private BigDecimal amount;
    private Integer bizType;
    private Integer orderStatus;
    private String orderStatusText;
    private LocalDateTime paidTime;
}
