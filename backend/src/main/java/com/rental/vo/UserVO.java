package com.rental.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class UserVO {

    private Long id;
    private String username;
    private String nickname;
    private String phone;
    private String email;
    private String avatar;
    private Integer gender;
    private String role;
    private Integer status;
    private LocalDateTime lastLoginTime;
    private LocalDateTime createTime;

    // 个人中心 / 用户管理统计字段
    private Long orderCount;
    private Long rentingCount;
    private Long completedCount;
    private BigDecimal totalSpent;
    private Long favoriteCount;
}
