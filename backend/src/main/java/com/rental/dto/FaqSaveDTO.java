package com.rental.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class FaqSaveDTO {

    @NotBlank(message = "请输入问题")
    @Size(max = 180, message = "问题最多 180 个字符")
    private String question;

    @NotBlank(message = "请输入解答")
    @Size(max = 900, message = "解答最多 900 个字符")
    private String answer;

    private Integer sort;

    @Min(value = 0, message = "状态参数不正确")
    @Max(value = 1, message = "状态参数不正确")
    private Integer status;
}
