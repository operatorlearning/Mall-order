package com.mall.order.controller;

import com.mall.order.common.PageResult;
import com.mall.order.common.Result;
import com.mall.order.service.ProductService;
import com.mall.order.vo.ProductVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 商品接口
 */
@Tag(name = "商品管理", description = "商品查询/详情/库存")
@RestController
@RequestMapping("/product")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @Operation(summary = "分页查询商品列表")
    @GetMapping("/list")
    public Result<PageResult<ProductVO>> listProducts(
            @Parameter(description = "页码") @RequestParam(required = false) Integer pageNum,
            @Parameter(description = "每页大小") @RequestParam(required = false) Integer pageSize,
            @Parameter(description = "分类ID") @RequestParam(required = false) Long categoryId,
            @Parameter(description = "搜索关键词") @RequestParam(required = false) String keyword) {
        return Result.success(productService.listProducts(pageNum, pageSize, categoryId, keyword));
    }

    @Operation(summary = "获取商品详情")
    @GetMapping("/detail/{id}")
    public Result<ProductVO> getProductDetail(
            @Parameter(description = "商品ID") @PathVariable Long id) {
        return Result.success(productService.getProductDetail(id));
    }

    @Operation(summary = "查询商品库存")
    @GetMapping("/stock/{productId}")
    public Result<Integer> getStock(
            @Parameter(description = "商品ID") @PathVariable Long productId) {
        return Result.success(productService.getStock(productId));
    }
}
