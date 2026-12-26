package com.rental.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class OrderVO {

    private Long id;
    private String orderNo;
    private Long userId;
    private String username;
    private String nickname;

    private Long computerId;
    private String computerName;
    private String computerImage;
    private BigDecimal dailyRent;
    private BigDecimal deposit;
    private Integer days;
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal rentAmount;
    private BigDecimal depositAmount;
    private BigDecimal totalAmount;
    private BigDecimal renewAmount;
    private Integer renewCount;

    private String receiverName;
    private String receiverPhone;
    private String receiverAddress;
    private String remark;

    private Integer status;
    private String statusText;
    private String rejectReason;
    private String cancelReason;

    private LocalDateTime payTime;
    private LocalDateTime approveTime;
    private LocalDateTime returnApplyTime;
    private LocalDateTime finishTime;
    private LocalDateTime cancelTime;
    private LocalDateTime createTime;

    /** 待支付/待续租的支付单信息 */
    private String pendingPaymentNo;
    private BigDecimal pendingPaymentAmount;
    private Integer pendingPaymentBizType;
    private Integer pendingPaymentDays;

    /** 是否已评价 */
    private Boolean reviewed;
    /** 当前逾期天数（租赁中/待归还时计算，未逾期为 0） */
    private Integer overdueDays;
}
