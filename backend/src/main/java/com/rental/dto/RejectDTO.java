package com.rental.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class RejectDTO {

    @NotBlank(message = "请填写拒绝原因")
    @Size(max = 200, message = "拒绝原因最多 200 个字符")
    private String reason;
}
