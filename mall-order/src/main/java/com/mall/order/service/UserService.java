package com.mall.order.service;

import com.mall.order.dto.UserLoginDTO;
import com.mall.order.dto.UserRegisterDTO;
import com.mall.order.vo.TokenVO;
import com.mall.order.vo.UserVO;

/**
 * 用户服务接口
 */
public interface UserService {

    /**
     * 用户注册
     */
    void register(UserRegisterDTO dto);

    /**
     * 用户登录
     */
    TokenVO login(UserLoginDTO dto);

    /**
     * 刷新Token
     */
    TokenVO refreshToken(String refreshToken);

    /**
     * 获取当前用户信息
     */
    UserVO getCurrentUserInfo();

    /**
     * 退出登录
     */
    void logout();
}
