package com.rental.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class MessageDTO {

    @NotBlank(message = "消息内容不能为空")
    @Size(max = 900, message = "消息内容最多 900 个字符")
    private String content;
}
