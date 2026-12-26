package com.rental.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rental.entity.ComputerStock;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface ComputerStockMapper extends BaseMapper<ComputerStock> {

    /**
     * 行锁读取库存记录（需在事务内调用）：管理员调整库存时与并发的下单/审核/归还等事务串行化
     */
    @Select("SELECT * FROM computer_stock WHERE computer_id = #{computerId} FOR UPDATE")
    ComputerStock lockByComputerId(@Param("computerId") Long computerId);

    @Update("UPDATE computer_stock SET available = available - 1, update_time = NOW() WHERE computer_id = #{computerId} AND available >= 1")
    int decreaseAvailable(@Param("computerId") Long computerId);

    @Update("UPDATE computer_stock SET available = available + 1, update_time = NOW() WHERE computer_id = #{computerId}")
    int increaseAvailable(@Param("computerId") Long computerId);

    @Update("UPDATE computer_stock SET rented = rented + 1, update_time = NOW() WHERE computer_id = #{computerId}")
    int increaseRented(@Param("computerId") Long computerId);

    @Update("UPDATE computer_stock SET rented = CASE WHEN rented > 0 THEN rented - 1 ELSE 0 END, available = available + 1, update_time = NOW() WHERE computer_id = #{computerId}")
    int returnOne(@Param("computerId") Long computerId);
}
