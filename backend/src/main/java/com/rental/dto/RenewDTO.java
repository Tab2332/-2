package com.rental.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

@Data
public class RenewDTO {

    @NotNull(message = "请输入续租天数")
    @Min(value = 1, message = "续租天数至少为 1 天")
    @Max(value = 180, message = "单次续租最长 180 天")
    private Integer days;
}
