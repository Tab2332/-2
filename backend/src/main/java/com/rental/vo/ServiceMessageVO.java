package com.rental.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ServiceMessageVO {

    private Long id;
    private Long ticketId;
    private Integer senderType;
    private Long senderId;
    private String senderName;
    private String senderAvatar;
    private String content;
    private LocalDateTime createTime;
}
