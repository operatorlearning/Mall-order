package com.mall.order.service.impl;

import com.mall.order.common.Constants;
import com.mall.order.dto.CartAddDTO;
import com.mall.order.entity.Product;
import com.mall.order.exception.BusinessException;
import com.mall.order.common.ResultCode;
import com.mall.order.mapper.ProductMapper;
import com.mall.order.service.CartService;
import com.mall.order.util.RedisUtil;
import com.mall.order.util.UserContext;
import com.mall.order.vo.CartVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 购物车服务实现
 * 基于Redis Hash结构: key=cart:{userId}, field=productId, value=quantity
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final RedisUtil redisUtil;
    private final ProductMapper productMapper;

    @Override
    public void addToCart(CartAddDTO dto) {
        Long userId = UserContext.getCurrentUserId();
        String cartKey = Constants.REDIS_CART + userId;

        // 验证商品
        Product product = productMapper.selectById(dto.getProductId());
        if (product == null || product.getStatus() != 1) {
            throw new BusinessException(ResultCode.PRODUCT_NOT_FOUND);
        }

        // 已有则增加数量, 没有则新增
        String field = String.valueOf(dto.getProductId());
        Object existing = redisUtil.hGet(cartKey, field);
        int newQuantity = dto.getQuantity();
        if (existing != null) {
            newQuantity += Integer.parseInt(existing.toString());
        }

        redisUtil.hSet(cartKey, field, newQuantity);
        log.info("购物车添加商品, userId={}, productId={}, quantity={}",
                userId, dto.getProductId(), newQuantity);
    }

    @Override
    public void updateQuantity(Long productId, Integer quantity) {
        Long userId = UserContext.getCurrentUserId();
        String cartKey = Constants.REDIS_CART + userId;

        if (quantity <= 0) {
            redisUtil.hDelete(cartKey, String.valueOf(productId));
        } else {
            redisUtil.hSet(cartKey, String.valueOf(productId), quantity);
        }
    }

    @Override
    public void removeFromCart(Long productId) {
        Long userId = UserContext.getCurrentUserId();
        String cartKey = Constants.REDIS_CART + userId;
        redisUtil.hDelete(cartKey, String.valueOf(productId));
    }

    @Override
    public void clearCart() {
        Long userId = UserContext.getCurrentUserId();
        redisUtil.delete(Constants.REDIS_CART + userId);
    }

    @Override
    public CartVO getCart() {
        Long userId = UserContext.getCurrentUserId();
        String cartKey = Constants.REDIS_CART + userId;
        Map<Object, Object> entries = redisUtil.hGetAll(cartKey);

        CartVO cartVO = new CartVO();
        List<CartVO.CartItemVO> items = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;
        int totalCount = 0;

        for (Map.Entry<Object, Object> entry : entries.entrySet()) {
            Long productId = Long.valueOf(entry.getKey().toString());
            int quantity = Integer.parseInt(entry.getValue().toString());

            Product product = productMapper.selectById(productId);
            if (product == null || product.getStatus() != 1) {
                // 商品已下架, 从购物车移除
                redisUtil.hDelete(cartKey, entry.getKey().toString());
                continue;
            }

            BigDecimal subtotal = product.getPrice().multiply(new BigDecimal(quantity));

            CartVO.CartItemVO itemVO = CartVO.CartItemVO.builder()
                    .productId(productId)
                    .productName(product.getName())
                    .productImage(product.getMainImage())
                    .price(product.getPrice())
                    .quantity(quantity)
                    .subtotal(subtotal)
                    .stockEnough(product.getStock() >= quantity)
                    .build();

            items.add(itemVO);
            totalAmount = totalAmount.add(subtotal);
            totalCount += quantity;
        }

        cartVO.setItems(items);
        cartVO.setTotalCount(totalCount);
        cartVO.setTotalAmount(totalAmount);
        return cartVO;
    }

    @Override
    public Integer getCartCount() {
        Long userId = UserContext.getCurrentUserId();
        String cartKey = Constants.REDIS_CART + userId;
        Map<Object, Object> entries = redisUtil.hGetAll(cartKey);
        return entries.values().stream()
                .mapToInt(v -> Integer.parseInt(v.toString()))
                .sum();
    }
}
