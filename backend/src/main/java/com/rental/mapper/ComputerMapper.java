package com.rental.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rental.entity.Computer;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;

public interface ComputerMapper extends BaseMapper<Computer> {

    @Update("UPDATE computer SET view_count = view_count + 1 WHERE id = #{id}")
    int incrementViewCount(@Param("id") Long id);

    @Update("UPDATE computer SET rent_count = rent_count + 1 WHERE id = #{id}")
    int incrementRentCount(@Param("id") Long id);

    @Update("UPDATE computer SET rating = #{rating}, review_count = #{reviewCount} WHERE id = #{id}")
    int updateRating(@Param("id") Long id, @Param("rating") BigDecimal rating, @Param("reviewCount") int reviewCount);

    @Select("SELECT DISTINCT brand FROM computer WHERE status = 1 ORDER BY brand")
    List<String> selectBrands();
}
