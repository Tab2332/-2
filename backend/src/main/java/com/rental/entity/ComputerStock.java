package com.rental.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("computer_stock")
public class ComputerStock {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long computerId;
    private Integer total;
    private Integer available;
    private Integer rented;
    private LocalDateTime updateTime;
}
