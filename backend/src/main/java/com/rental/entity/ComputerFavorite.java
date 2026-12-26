package com.rental.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("computer_favorite")
public class ComputerFavorite {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long computerId;
    private LocalDateTime createTime;
}
