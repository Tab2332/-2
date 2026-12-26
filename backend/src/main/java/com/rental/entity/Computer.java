package com.rental.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("computer")
public class Computer {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String brand;
    private String model;
    private Long categoryId;
    private String cpu;
    private String gpu;
    private String ram;
    private String storage;
    private String screen;
    private String os;
    private String description;
    private String image;
    private BigDecimal dailyRent;
    private BigDecimal deposit;
    private BigDecimal originalPrice;
    private String tags;
    private Integer status;
    private Integer rentCount;
    private Integer viewCount;
    private BigDecimal rating;
    private Integer reviewCount;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
