package com.rental.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class ReplyDTO {

    @NotBlank(message = "请输入回复内容")
    @Size(max = 400, message = "回复内容最多 400 个字符")
    private String reply;
}
