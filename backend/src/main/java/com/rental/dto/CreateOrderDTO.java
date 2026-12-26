package com.rental.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import java.time.LocalDate;

@Data
public class CreateOrderDTO {

    @NotNull(message = "请选择要租赁的电脑")
    private Long computerId;

    @NotNull(message = "请选择租赁天数")
    @Min(value = 1, message = "租赁天数至少为 1 天")
    @Max(value = 365, message = "单次租赁最长 365 天")
    private Integer days;

    @NotNull(message = "请选择起租日期")
    private LocalDate startDate;

    @NotBlank(message = "请填写收货人姓名")
    @Size(max = 30, message = "收货人姓名过长")
    private String receiverName;

    @NotBlank(message = "请填写收货人手机号")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "收货人手机号格式不正确")
    private String receiverPhone;

    @NotBlank(message = "请填写收货地址")
    @Size(max = 200, message = "收货地址过长")
    private String receiverAddress;

    @Size(max = 200, message = "备注最多 200 个字符")
    private String remark;

    @NotBlank(message = "下单令牌缺失，请刷新页面后重试")
    private String submitToken;
}
