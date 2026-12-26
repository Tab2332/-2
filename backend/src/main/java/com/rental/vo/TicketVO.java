package com.rental.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class TicketVO {

    private Long id;
    private String ticketNo;
    private Long userId;
    private String username;
    private String nickname;
    private String avatar;
    private Long orderId;
    private String orderNo;
    private Integer type;
    private String typeText;
    private String title;
    private Integer status;
    private String statusText;
    private String lastMessage;
    private LocalDateTime lastTime;
    private LocalDateTime createTime;

    private List<ServiceMessageVO> messages;
    private Integer messageCount;
}
