package com.mall.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.order.common.Constants;
import com.mall.order.common.PageResult;
import com.mall.order.common.ResultCode;
import com.mall.order.entity.Product;
import com.mall.order.entity.ProductCategory;
import com.mall.order.exception.BusinessException;
import com.mall.order.mapper.ProductCategoryMapper;
import com.mall.order.mapper.ProductMapper;
import com.mall.order.service.ProductService;
import com.mall.order.service.StockService;
import com.mall.order.util.RedisUtil;
import com.mall.order.vo.ProductVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 商品服务实现
 * 查询走缓存, 支持分页/分类/关键词搜索
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductMapper productMapper;
    private final ProductCategoryMapper categoryMapper;
    private final RedisUtil redisUtil;
    private final StockService stockService;

    @Override
    public PageResult<ProductVO> listProducts(Integer pageNum, Integer pageSize,
                                               Long categoryId, String keyword) {
        pageNum = pageNum == null ? Constants.DEFAULT_PAGE_NUM : pageNum;
        pageSize = pageSize == null ? Constants.DEFAULT_PAGE_SIZE : pageSize;
        pageSize = Math.min(pageSize, Constants.MAX_PAGE_SIZE);

        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Product::getStatus, 1);
        wrapper.eq(Product::getDeleted, 0);

        if (categoryId != null) {
            wrapper.eq(Product::getCategoryId, categoryId);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Product::getName, keyword)
                    .or().like(Product::getDescription, keyword));
        }
        wrapper.orderByDesc(Product::getSales);

        Page<Product> page = productMapper.selectPage(
                new Page<>(pageNum, pageSize), wrapper);

        List<ProductVO> voList = page.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());

        return PageResult.of(voList, page.getTotal(), pageNum, pageSize);
    }

    @Override
    public ProductVO getProductDetail(Long id) {
        // 先查缓存
        String cacheKey = Constants.REDIS_PRODUCT_DETAIL + id;
        Object cached = redisUtil.get(cacheKey);
        if (cached instanceof ProductVO) {
            return (ProductVO) cached;
        }

        // 查数据库
        Product product = productMapper.selectById(id);
        if (product == null || product.getDeleted() == 1) {
            throw new BusinessException(ResultCode.PRODUCT_NOT_FOUND);
        }

        ProductVO vo = convertToVO(product);

        // 放入缓存 (1小时过期, 加随机值防止缓存雪崩)
        long expire = 3600 + (long) (Math.random() * 600);
        redisUtil.set(cacheKey, vo, expire, TimeUnit.SECONDS);

        return vo;
    }

    @Override
    public Integer getStock(Long productId) {
        // 优先从Redis获取
        Integer stock = stockService.getStockFromRedis(productId);
        if (stock != null) {
            return stock;
        }
        // Redis中没有, 从DB查询
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BusinessException(ResultCode.PRODUCT_NOT_FOUND);
        }
        return product.getStock();
    }

    @Override
    public void warmUpStock(Long productId) {
        Product product = productMapper.selectById(productId);
        if (product != null) {
            stockService.warmUpStock(productId, product.getStock());
        }
    }

    private ProductVO convertToVO(Product product) {
        ProductVO vo = new ProductVO();
        vo.setId(product.getId());
        vo.setName(product.getName());
        vo.setDescription(product.getDescription());
        vo.setCategoryId(product.getCategoryId());
        vo.setPrice(product.getPrice());
        vo.setOriginalPrice(product.getOriginalPrice());
        vo.setStock(product.getStock());
        vo.setSales(product.getSales());
        vo.setMainImage(product.getMainImage());
        vo.setImages(product.getImages());
        vo.setDetail(product.getDetail());
        vo.setStatus(product.getStatus());
        vo.setCreateTime(product.getCreateTime());

        // 查询分类名称
        if (product.getCategoryId() != null) {
            ProductCategory category = categoryMapper.selectById(product.getCategoryId());
            if (category != null) {
                vo.setCategoryName(category.getName());
            }
        }

        return vo;
    }
}
