package com.rental.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CategoryVO {

    private Long id;
    private String name;
    private String icon;
    private String description;
    private Integer sort;
    private Long computerCount;
    private LocalDateTime createTime;
}
