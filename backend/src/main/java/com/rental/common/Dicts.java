package com.rental.common;

/**
 * 字典文案：支付、工单、维护等
 */
public final class Dicts {

    public static final int PAY_BIZ_ORDER = 1;
    public static final int PAY_BIZ_RENEW = 2;
    public static final int PAY_BIZ_REFUND = 3;

    public static final int PAY_STATUS_PENDING = 0;
    public static final int PAY_STATUS_SUCCESS = 1;
    public static final int PAY_STATUS_CLOSED = 2;

    private Dicts() {
    }

    public static String payBizLabel(Integer bizType) {
        if (bizType == null) {
            return "";
        }
        switch (bizType) {
            case PAY_BIZ_ORDER:
                return "订单支付";
            case PAY_BIZ_RENEW:
                return "续租支付";
            case PAY_BIZ_REFUND:
                return "退款";
            default:
                return "其他";
        }
    }

    public static String payStatusLabel(Integer status) {
        if (status == null) {
            return "";
        }
        switch (status) {
            case PAY_STATUS_PENDING:
                return "待支付";
            case PAY_STATUS_SUCCESS:
                return "成功";
            case PAY_STATUS_CLOSED:
                return "已关闭";
            default:
                return "未知";
        }
    }

    public static String payTypeLabel(String payType) {
        if (payType == null) {
            return "-";
        }
        switch (payType.toUpperCase()) {
            case "ALIPAY":
                return "支付宝";
            case "WECHAT":
                return "微信支付";
            case "REFUND":
                return "原路退回";
            default:
                return payType;
        }
    }

    public static String ticketTypeLabel(Integer type) {
        if (type == null) {
            return "";
        }
        switch (type) {
            case 1:
                return "租机咨询";
            case 2:
                return "故障报修";
            case 3:
                return "服务投诉";
            case 4:
                return "产品建议";
            default:
                return "其他";
        }
    }

    public static String ticketStatusLabel(Integer status) {
        if (status == null) {
            return "";
        }
        switch (status) {
            case 0:
                return "待处理";
            case 1:
                return "已回复";
            case 2:
                return "已关闭";
            default:
                return "未知";
        }
    }

    public static String maintenanceTypeLabel(Integer type) {
        if (type == null) {
            return "";
        }
        switch (type) {
            case 1:
                return "定期保养";
            case 2:
                return "故障维修";
            case 3:
                return "清洁消毒";
            default:
                return "其他";
        }
    }

    public static String maintenanceStatusLabel(Integer status) {
        if (status == null) {
            return "";
        }
        return status == 1 ? "已完成" : "处理中";
    }
}
