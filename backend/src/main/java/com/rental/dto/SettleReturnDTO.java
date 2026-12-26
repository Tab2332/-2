package com.rental.dto;

import lombok.Data;

import javax.validation.constraints.DecimalMax;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class SettleReturnDTO {

    @NotNull(message = "请输入损坏赔偿费用，无损坏请填 0")
    @DecimalMin(value = "0", message = "赔偿费用不能为负数")
    @DecimalMax(value = "100000", message = "赔偿费用过大")
    private BigDecimal damageFee;

    @Size(max = 400, message = "验收说明最多 400 个字符")
    private String inspectNote;

    /**
     * 实际归还日期，不传则默认今天（用于计算逾期天数）
     */
    private LocalDate actualReturnDate;
}
