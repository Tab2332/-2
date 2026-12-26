package com.rental.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;

@Data
public class PayDTO {

    @NotBlank(message = "请选择支付方式")
    @Pattern(regexp = "ALIPAY|WECHAT", message = "不支持的支付方式")
    private String payType;
}
