package com.rental.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

@Data
public class ReviewDTO {

    @NotNull(message = "请选择评分")
    @Min(value = 1, message = "评分范围为 1-5 星")
    @Max(value = 5, message = "评分范围为 1-5 星")
    private Integer rating;

    @NotBlank(message = "请填写评价内容")
    @Size(max = 800, message = "评价内容最多 800 个字符")
    private String content;
}
