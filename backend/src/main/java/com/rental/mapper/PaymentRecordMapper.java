package com.rental.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rental.entity.PaymentRecord;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface PaymentRecordMapper extends BaseMapper<PaymentRecord> {

    /**
     * 净收入 = 成功的订单支付 + 续租支付 - 退款
     */
    @Select("SELECT COALESCE(SUM(CASE WHEN biz_type IN (1, 2) THEN amount ELSE -amount END), 0) " +
            "FROM payment_record WHERE status = 1")
    BigDecimal sumNetRevenueAll();

    @Select("SELECT COALESCE(SUM(CASE WHEN biz_type IN (1, 2) THEN amount ELSE -amount END), 0) " +
            "FROM payment_record WHERE status = 1 AND pay_time >= #{start}")
    BigDecimal sumNetRevenueSince(@Param("start") LocalDateTime start);

    @Select("SELECT COALESCE(SUM(CASE WHEN biz_type IN (1, 2) THEN amount ELSE -amount END), 0) " +
            "FROM payment_record WHERE status = 1 AND user_id = #{userId}")
    BigDecimal sumNetRevenueByUser(@Param("userId") Long userId);

    /**
     * 批量统计一组用户的累计净消费，供管理端用户列表一次聚合，避免逐行查询（N+1）
     */
    @Select("<script>" +
            "SELECT user_id AS userId, COALESCE(SUM(CASE WHEN biz_type IN (1, 2) THEN amount ELSE -amount END), 0) AS total " +
            "FROM payment_record WHERE status = 1 AND user_id IN " +
            "<foreach collection='userIds' item='id' open='(' separator=',' close=')'>#{id}</foreach> " +
            "GROUP BY user_id" +
            "</script>")
    List<Map<String, Object>> sumNetRevenueByUsers(@Param("userIds") List<Long> userIds);
}
