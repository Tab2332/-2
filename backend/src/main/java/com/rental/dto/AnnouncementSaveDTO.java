package com.rental.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class AnnouncementSaveDTO {

    @NotBlank(message = "请输入公告标题")
    @Size(max = 80, message = "标题最多 80 个字符")
    private String title;

    @NotBlank(message = "请输入公告内容")
    @Size(max = 5000, message = "公告内容最多 5000 个字符")
    private String content;

    @Min(value = 0, message = "置顶参数不正确")
    @Max(value = 1, message = "置顶参数不正确")
    private Integer pinned;

    @Min(value = 0, message = "状态参数不正确")
    @Max(value = 1, message = "状态参数不正确")
    private Integer status;
}
