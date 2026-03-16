package com.mall.order.controller;

import com.mall.order.common.Result;
import com.mall.order.dto.CartAddDTO;
import com.mall.order.service.CartService;
import com.mall.order.vo.CartVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 购物车接口
 */
@Tag(name = "购物车", description = "购物车增删改查")
@RestController
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @Operation(summary = "添加商品到购物车")
    @PostMapping("/add")
    public Result<Void> addToCart(@Valid @RequestBody CartAddDTO dto) {
        cartService.addToCart(dto);
        return Result.success();
    }

    @Operation(summary = "更新购物车商品数量")
    @PutMapping("/update")
    public Result<Void> updateQuantity(
            @Parameter(description = "商品ID") @RequestParam Long productId,
            @Parameter(description = "数量") @RequestParam Integer quantity) {
        cartService.updateQuantity(productId, quantity);
        return Result.success();
    }

    @Operation(summary = "从购物车删除商品")
    @DeleteMapping("/remove/{productId}")
    public Result<Void> removeFromCart(
            @Parameter(description = "商品ID") @PathVariable Long productId) {
        cartService.removeFromCart(productId);
        return Result.success();
    }

    @Operation(summary = "清空购物车")
    @DeleteMapping("/clear")
    public Result<Void> clearCart() {
        cartService.clearCart();
        return Result.success();
    }

    @Operation(summary = "获取购物车")
    @GetMapping
    public Result<CartVO> getCart() {
        return Result.success(cartService.getCart());
    }

    @Operation(summary = "获取购物车商品数量")
    @GetMapping("/count")
    public Result<Integer> getCartCount() {
        return Result.success(cartService.getCartCount());
    }
}
