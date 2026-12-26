package com.rental.dto;

import lombok.Data;

import javax.validation.constraints.DecimalMax;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class MaintenanceSaveDTO {

    @NotNull(message = "请选择电脑")
    private Long computerId;

    @NotNull(message = "请选择维护类型")
    @Min(value = 1, message = "维护类型不正确")
    @Max(value = 3, message = "维护类型不正确")
    private Integer type;

    @NotBlank(message = "请输入维护主题")
    @Size(max = 80, message = "维护主题最多 80 个字符")
    private String title;

    @Size(max = 400, message = "维护说明最多 400 个字符")
    private String description;

    @DecimalMin(value = "0", message = "维护费用不能为负数")
    @DecimalMax(value = "100000", message = "维护费用过大")
    private BigDecimal cost;

    @Min(value = 0, message = "状态参数不正确")
    @Max(value = 1, message = "状态参数不正确")
    private Integer status;

    @Size(max = 30, message = "处理人最多 30 个字符")
    private String handler;

    private LocalDateTime startTime;

    private LocalDateTime finishTime;
}
