package com.mall.order.controller;

import com.mall.order.annotation.OperLog;
import com.mall.order.common.Result;
import com.mall.order.dto.UserLoginDTO;
import com.mall.order.dto.UserRegisterDTO;
import com.mall.order.service.UserService;
import com.mall.order.vo.TokenVO;
import com.mall.order.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 用户接口
 */
@Tag(name = "用户管理", description = "注册/登录/用户信息")
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "用户注册")
    @PostMapping("/register")
    @OperLog(module = "用户管理", operation = "用户注册")
    public Result<Void> register(@Valid @RequestBody UserRegisterDTO dto) {
        userService.register(dto);
        return Result.success();
    }

    @Operation(summary = "用户登录")
    @PostMapping("/login")
    @OperLog(module = "用户管理", operation = "用户登录")
    public Result<TokenVO> login(@Valid @RequestBody UserLoginDTO dto) {
        return Result.success(userService.login(dto));
    }

    @Operation(summary = "刷新Token")
    @PostMapping("/refresh-token")
    public Result<TokenVO> refreshToken(@RequestParam String refreshToken) {
        return Result.success(userService.refreshToken(refreshToken));
    }

    @Operation(summary = "获取当前用户信息")
    @GetMapping("/info")
    public Result<UserVO> getCurrentUserInfo() {
        return Result.success(userService.getCurrentUserInfo());
    }

    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    @OperLog(module = "用户管理", operation = "退出登录")
    public Result<Void> logout() {
        userService.logout();
        return Result.success();
    }
}
