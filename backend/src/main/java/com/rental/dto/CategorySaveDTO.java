package com.rental.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class CategorySaveDTO {

    @NotBlank(message = "请输入分类名称")
    @Size(max = 30, message = "分类名称最多 30 个字符")
    private String name;

    @Size(max = 10, message = "图标过长")
    private String icon;

    @Size(max = 200, message = "分类描述最多 200 个字符")
    private String description;

    private Integer sort;
}
