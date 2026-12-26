package com.rental.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class PaymentVO {

    private Long id;
    private String paymentNo;
    private Long orderId;
    private String orderNo;
    private Long userId;
    private String username;
    private String nickname;
    private BigDecimal amount;
    private Integer bizType;
    private String bizTypeText;
    private String payType;
    private String payTypeText;
    private Integer status;
    private String statusText;
    private String tradeNo;
    private Integer extendDays;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime payTime;
}
