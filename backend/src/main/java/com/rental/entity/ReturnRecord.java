package com.rental.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("return_record")
public class ReturnRecord {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private String orderNo;
    private Long userId;
    private Long computerId;
    private String computerName;
    private LocalDateTime applyTime;
    private LocalDateTime finishTime;
    private LocalDate actualReturnDate;
    private Integer overdueDays;
    private BigDecimal overdueFee;
    private BigDecimal damageFee;
    private BigDecimal deductAmount;
    private BigDecimal refundAmount;
    private BigDecimal extraFee;
    private String inspectNote;
    private String inspector;
    private Integer status;
    private LocalDateTime createTime;
}
