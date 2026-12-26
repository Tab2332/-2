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

@Data
public class ComputerSaveDTO {

    @NotBlank(message = "请输入电脑名称")
    @Size(max = 90, message = "电脑名称最多 90 个字符")
    private String name;

    @NotBlank(message = "请输入品牌")
    @Size(max = 40, message = "品牌最多 40 个字符")
    private String brand;

    @Size(max = 90, message = "型号最多 90 个字符")
    private String model;

    @NotNull(message = "请选择分类")
    private Long categoryId;

    @Size(max = 90, message = "处理器描述过长")
    private String cpu;

    @Size(max = 90, message = "显卡描述过长")
    private String gpu;

    @Size(max = 40, message = "内存描述过长")
    private String ram;

    @Size(max = 90, message = "存储描述过长")
    private String storage;

    @Size(max = 90, message = "屏幕描述过长")
    private String screen;

    @Size(max = 40, message = "系统描述过长")
    private String os;

    @Size(max = 2000, message = "详细介绍最多 2000 个字符")
    private String description;

    @Size(max = 200, message = "图片地址过长")
    private String image;

    @NotNull(message = "请输入日租金")
    @DecimalMin(value = "0.01", message = "日租金必须大于 0")
    @DecimalMax(value = "99999", message = "日租金过大")
    private BigDecimal dailyRent;

    @NotNull(message = "请输入押金")
    @DecimalMin(value = "0", message = "押金不能为负数")
    @DecimalMax(value = "999999", message = "押金过大")
    private BigDecimal deposit;

    @DecimalMin(value = "0", message = "市场参考价不能为负数")
    private BigDecimal originalPrice;

    @Size(max = 200, message = "标签过长")
    private String tags;

    @Min(value = 0, message = "状态参数不正确")
    @Max(value = 1, message = "状态参数不正确")
    private Integer status;

    @NotNull(message = "请输入总库存")
    @Min(value = 0, message = "总库存不能为负数")
    @Max(value = 9999, message = "总库存过大")
    private Integer totalStock;
}
