package com.rental.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ReviewVO {

    private Long id;
    private Long orderId;
    private Long userId;
    private String username;
    private String nickname;
    private String avatar;
    private Long computerId;
    private String computerName;
    private Integer rating;
    private String content;
    private String reply;
    private LocalDateTime replyTime;
    private LocalDateTime createTime;
}
