package com.rental.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("rental_order")
public class RentalOrder {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private Long userId;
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
    private String rejectReason;
    private String cancelReason;
    private LocalDateTime payTime;
    private LocalDateTime approveTime;
    private LocalDateTime returnApplyTime;
    private LocalDateTime finishTime;
    private LocalDateTime cancelTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
