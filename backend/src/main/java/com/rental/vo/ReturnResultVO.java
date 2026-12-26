package com.rental.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ReturnResultVO {

    private Long orderId;
    private String orderNo;
    private Integer overdueDays;
    private BigDecimal overdueFee;
    private BigDecimal damageFee;
    private BigDecimal deductAmount;
    private BigDecimal refundAmount;
    private BigDecimal extraFee;
}
