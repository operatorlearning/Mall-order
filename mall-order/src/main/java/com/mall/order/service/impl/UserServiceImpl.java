package com.mall.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.order.common.Constants;
import com.mall.order.common.ResultCode;
import com.mall.order.dto.UserLoginDTO;
import com.mall.order.dto.UserRegisterDTO;
import com.mall.order.entity.User;
import com.mall.order.exception.BusinessException;
import com.mall.order.mapper.UserMapper;
import com.mall.order.security.JwtTokenProvider;
import com.mall.order.service.UserService;
import com.mall.order.util.RedisUtil;
import com.mall.order.util.UserContext;
import com.mall.order.vo.TokenVO;
import com.mall.order.vo.UserVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.concurrent.TimeUnit;

/**
 * 用户服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final RedisUtil redisUtil;

    @Override
    @Transactional
    public void register(UserRegisterDTO dto) {
        // 校验用户名唯一
        Long count = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername()));
        if (count > 0) {
            throw new BusinessException(ResultCode.USERNAME_EXISTS);
        }

        // 校验手机号唯一
        count = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getPhone, dto.getPhone()));
        if (count > 0) {
            throw new BusinessException(ResultCode.PHONE_EXISTS);
        }

        // 创建用户
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setNickname(dto.getNickname());
        user.setPhone(dto.getPhone());
        user.setEmail(dto.getEmail());
        user.setRole(Constants.ROLE_USER);
        user.setBalance(0L);
        user.setStatus(1);
        userMapper.insert(user);

        log.info("用户注册成功: {}", dto.getUsername());
    }

    @Override
    public TokenVO login(UserLoginDTO dto) {
        // 查询用户
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>()
                        .eq(User::getUsername, dto.getUsername()));

        if (user == null) {
            throw new BusinessException(ResultCode.LOGIN_FAILED);
        }

        // 校验密码
        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.LOGIN_FAILED);
        }

        // 校验状态
        if (user.getStatus() != 1) {
            throw new BusinessException(ResultCode.ACCOUNT_DISABLED);
        }

        // 生成双Token
        String accessToken = jwtTokenProvider.createAccessToken(
                user.getId(), user.getUsername(), user.getRole());
        String refreshToken = jwtTokenProvider.createRefreshToken(
                user.getId(), user.getUsername(), user.getRole());

        // 缓存Token (用于主动失效)
        redisUtil.set(Constants.REDIS_USER_TOKEN + user.getId(),
                accessToken, jwtTokenProvider.getAccessTokenExpire(), TimeUnit.MILLISECONDS);

        // 构建用户信息
        UserVO userVO = buildUserVO(user);

        log.info("用户登录成功: {}", user.getUsername());

        return TokenVO.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expireIn(jwtTokenProvider.getAccessTokenExpire())
                .userInfo(userVO)
                .build();
    }

    @Override
    public TokenVO refreshToken(String refreshToken) {
        // 验证RefreshToken
        if (!jwtTokenProvider.validateToken(refreshToken)) {
            throw new BusinessException(ResultCode.TOKEN_INVALID);
        }
        if (!jwtTokenProvider.isRefreshToken(refreshToken)) {
            throw new BusinessException(ResultCode.TOKEN_INVALID);
        }

        // 解析用户信息
        Long userId = jwtTokenProvider.getUserId(refreshToken);
        User user = userMapper.selectById(userId);
        if (user == null || user.getStatus() != 1) {
            throw new BusinessException(ResultCode.ACCOUNT_DISABLED);
        }

        // 生成新Token
        String newAccessToken = jwtTokenProvider.createAccessToken(
                user.getId(), user.getUsername(), user.getRole());
        String newRefreshToken = jwtTokenProvider.createRefreshToken(
                user.getId(), user.getUsername(), user.getRole());

        // 更新缓存
        redisUtil.set(Constants.REDIS_USER_TOKEN + user.getId(),
                newAccessToken, jwtTokenProvider.getAccessTokenExpire(), TimeUnit.MILLISECONDS);

        return TokenVO.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .expireIn(jwtTokenProvider.getAccessTokenExpire())
                .userInfo(buildUserVO(user))
                .build();
    }

    @Override
    public UserVO getCurrentUserInfo() {
        Long userId = UserContext.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return buildUserVO(user);
    }

    @Override
    public void logout() {
        Long userId = UserContext.getCurrentUserId();
        if (userId != null) {
            redisUtil.delete(Constants.REDIS_USER_TOKEN + userId);
            log.info("用户退出登录: userId={}", userId);
        }
    }

    private UserVO buildUserVO(User user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setPhone(user.getPhone());
        vo.setEmail(user.getEmail());
        vo.setAvatar(user.getAvatar());
        vo.setRole(user.getRole());
        // 余额: 分转元
        vo.setBalance(new BigDecimal(user.getBalance())
                .divide(new BigDecimal(100), 2, java.math.RoundingMode.HALF_UP).toString());
        return vo;
    }
}
