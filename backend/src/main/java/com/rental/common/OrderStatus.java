package com.rental.common;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 订单状态定义
 * 0待支付 1待审核 2租赁中 3待归还 4已完成 5已取消 6已拒绝
 */
public final class OrderStatus {

    public static final int PENDING_PAY = 0;
    public static final int PENDING_REVIEW = 1;
    public static final int RENTING = 2;
    public static final int RETURNING = 3;
    public static final int COMPLETED = 4;
    public static final int CANCELLED = 5;
    public static final int REJECTED = 6;

    private OrderStatus() {
    }

    public static String label(Integer status) {
        if (status == null) {
            return "";
        }
        switch (status) {
            case PENDING_PAY:
                return "待支付";
            case PENDING_REVIEW:
                return "待审核";
            case RENTING:
                return "租赁中";
            case RETURNING:
                return "待归还";
            case COMPLETED:
                return "已完成";
            case CANCELLED:
                return "已取消";
            case REJECTED:
                return "已拒绝";
            default:
                return "未知";
        }
    }

    public static Map<Integer, String> all() {
        Map<Integer, String> map = new LinkedHashMap<>();
        map.put(PENDING_PAY, "待支付");
        map.put(PENDING_REVIEW, "待审核");
        map.put(RENTING, "租赁中");
        map.put(RETURNING, "待归还");
        map.put(COMPLETED, "已完成");
        map.put(CANCELLED, "已取消");
        map.put(REJECTED, "已拒绝");
        return map;
    }

    /** 是否仍占用库存（未完成、未取消、未拒绝） */
    public static boolean occupiesStock(int status) {
        return status == PENDING_PAY || status == PENDING_REVIEW || status == RENTING || status == RETURNING;
    }

    /** 是否已计入正式租赁（审核通过及之后） */
    public static boolean isRented(int status) {
        return status == RENTING || status == RETURNING || status == COMPLETED;
    }
}
