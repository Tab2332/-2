package com.rental.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
public class LoginDTO {

    @NotBlank(message = "请输入用户名")
    private String username;

    @NotBlank(message = "请输入密码")
    private String password;

    @NotBlank(message = "请获取验证码")
    private String captchaUuid;

    @NotBlank(message = "请输入验证码结果")
    private String captchaCode;
}
