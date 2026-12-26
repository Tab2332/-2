package com.rental.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ComputerVO {

    private Long id;
    private String name;
    private String brand;
    private String model;
    private Long categoryId;
    private String categoryName;
    private String categoryIcon;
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
    private List<String> tagList;
    private Integer status;
    private Integer rentCount;
    private Integer viewCount;
    private BigDecimal rating;
    private Integer reviewCount;
    private Integer totalStock;
    private Integer availableStock;
    private Integer rentedStock;
    private Boolean favorited;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    /** 详情页返回的最新评价，列表接口为空 */
    private List<ReviewVO> reviews;
}
