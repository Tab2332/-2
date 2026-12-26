package com.rental.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class OverviewVO {

    private Long userCount;
    private Long computerCount;
    private Long onShelfCount;
    private Long orderCount;
    private Long pendingPayCount;
    private Long pendingReviewCount;
    private Long rentingCount;
    private Long pendingReturnCount;
    private Long completedCount;
    private BigDecimal totalRevenue;
    private BigDecimal todayRevenue;
    private BigDecimal monthRevenue;
    private Long todayOrders;
    private Long todayNewUsers;
    private Long totalStock;
    private Long availableStock;
    private Long rentedStock;
    private Long openTickets;
    private Long maintenanceCount;
}
