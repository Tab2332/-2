package com.rental.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TrendPoint {

    private String date;
    private String fullDate;
    private Long orderCount;
    private BigDecimal revenue;
    private Long newUsers;
}
