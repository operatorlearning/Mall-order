package com.mall.order.security;

import lombok.Data;

import java.io.Serializable;

/**
 * 登录用户信息 (存储在SecurityContext中)
 */
@Data
public class LoginUser implements Serializable {

    private Long userId;
    private String username;
    private String role;
}
