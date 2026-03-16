package com.mall.order.service;

import com.mall.order.common.PageResult;
import com.mall.order.vo.ProductVO;

/**
 * 商品服务接口
 */
public interface ProductService {

    /**
     * 分页查询商品
     */
    PageResult<ProductVO> listProducts(Integer pageNum, Integer pageSize,
                                        Long categoryId, String keyword);

    /**
     * 获取商品详情 (走缓存)
     */
    ProductVO getProductDetail(Long id);

    /**
     * 查询商品实时库存
     */
    Integer getStock(Long productId);

    /**
     * 预热商品库存到Redis
     */
    void warmUpStock(Long productId);
}
