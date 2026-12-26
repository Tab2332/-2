package com.rental.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

@Data
public class StatusDTO {

    @NotNull(message = "状态参数不能为空")
    private Integer status;
}
