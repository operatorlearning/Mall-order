package com.mall.order.service;

import com.mall.order.dto.CartAddDTO;
import com.mall.order.vo.CartVO;

/**
 * 购物车服务接口
 * 基于Redis Hash实现
 */
public interface CartService {

    /**
     * 添加商品到购物车
     */
    void addToCart(CartAddDTO dto);

    /**
     * 更新购物车数量
     */
    void updateQuantity(Long productId, Integer quantity);

    /**
     * 删除购物车商品
     */
    void removeFromCart(Long productId);

    /**
     * 清空购物车
     */
    void clearCart();

    /**
     * 获取购物车
     */
    CartVO getCart();

    /**
     * 获取购物车商品数量
     */
    Integer getCartCount();
}
