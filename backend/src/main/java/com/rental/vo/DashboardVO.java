package com.rental.vo;

import lombok.Data;

import java.util.List;

@Data
public class DashboardVO {

    private OverviewVO overview;
    private List<TrendPoint> trend;
    private List<NameValue> categoryDist;
    private List<NameValue> statusDist;
    private List<HotRankVO> hotRank;
    private List<OrderVO> recentOrders;
    /** 数据生成时间（缓存时间） */
    private String generatedAt;
}
