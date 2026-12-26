package com.rental.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

@Data
public class TicketCreateDTO {

    @NotNull(message = "请选择问题类型")
    @Min(value = 1, message = "问题类型不正确")
    @Max(value = 4, message = "问题类型不正确")
    private Integer type;

    @NotBlank(message = "请输入标题")
    @Size(max = 80, message = "标题最多 80 个字符")
    private String title;

    @NotBlank(message = "请描述您遇到的问题")
    @Size(max = 900, message = "描述内容最多 900 个字符")
    private String content;

    private Long orderId;
}
