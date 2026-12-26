package com.rental.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("service_message")
public class ServiceMessage {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long ticketId;
    private Integer senderType;
    private Long senderId;
    private String content;
    private LocalDateTime createTime;
}
