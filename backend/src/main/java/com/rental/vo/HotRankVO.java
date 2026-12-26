package com.rental.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class HotRankVO {

    private Integer rank;
    private Long computerId;
    private String name;
    private String brand;
    private String image;
    private String categoryName;
    private BigDecimal dailyRent;
    private BigDecimal deposit;
    private BigDecimal rating;
    private Integer rentCount;
    private Integer availableStock;
    /** 热度值（Redis ZSet score） */
    private Long score;
}
