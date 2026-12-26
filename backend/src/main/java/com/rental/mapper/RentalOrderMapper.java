package com.rental.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rental.entity.RentalOrder;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface RentalOrderMapper extends BaseMapper<RentalOrder> {

    /**
     * 各分类的租赁订单量（排除取消与拒绝的订单），用于统计报表
     */
    @Select("SELECT c.name AS name, COUNT(*) AS value " +
            "FROM rental_order o " +
            "JOIN computer pc ON o.computer_id = pc.id " +
            "JOIN computer_category c ON pc.category_id = c.id " +
            "WHERE o.status IN (1, 2, 3, 4) " +
            "GROUP BY c.id, c.name ORDER BY value DESC")
    List<Map<String, Object>> selectCategoryStats();

    @Select("SELECT status AS code, COUNT(*) AS cnt FROM rental_order GROUP BY status")
    List<Map<String, Object>> selectStatusCounts();

    /**
     * 批量统计一组用户的订单数量，供管理端用户列表一次聚合，避免逐行查询（N+1）
     */
    @Select("<script>" +
            "SELECT user_id AS userId, COUNT(*) AS cnt FROM rental_order WHERE user_id IN " +
            "<foreach collection='userIds' item='id' open='(' separator=',' close=')'>#{id}</foreach> " +
            "GROUP BY user_id" +
            "</script>")
    List<Map<String, Object>> selectUserOrderCounts(@Param("userIds") List<Long> userIds);
}
