package com.mall.order.controller;

import com.mall.order.annotation.OperLog;
import com.mall.order.annotation.RateLimit;
import com.mall.order.common.PageResult;
import com.mall.order.common.Result;
import com.mall.order.dto.OrderCreateDTO;
import com.mall.order.service.OrderService;
import com.mall.order.vo.OrderVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 订单接口
 */
@Tag(name = "订单管理", description = "下单/查询/取消/确认收货")
@RestController
@RequestMapping("/order")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @Operation(summary = "获取幂等性Token", description = "下单前先获取, 防止重复提交")
    @GetMapping("/idempotent-token")
    public Result<String> getIdempotentToken() {
        return Result.success(orderService.getIdempotentToken());
    }

    @Operation(summary = "创建订单")
    @PostMapping("/create")
    @OperLog(module = "订单管理", operation = "创建订单")
    @RateLimit(count = 5, period = 1) // 每秒最多5次
    public Result<String> createOrder(@Valid @RequestBody OrderCreateDTO dto) {
        String orderNo = orderService.createOrder(dto);
        return Result.success("下单成功", orderNo);
    }

    @Operation(summary = "查询订单详情")
    @GetMapping("/detail/{orderNo}")
    public Result<OrderVO> getOrderDetail(
            @Parameter(description = "订单号") @PathVariable String orderNo) {
        return Result.success(orderService.getOrderDetail(orderNo));
    }

    @Operation(summary = "查询我的订单列表")
    @GetMapping("/my-orders")
    public Result<PageResult<OrderVO>> listMyOrders(
            @Parameter(description = "页码") @RequestParam(required = false) Integer pageNum,
            @Parameter(description = "每页大小") @RequestParam(required = false) Integer pageSize,
            @Parameter(description = "订单状态: 0待支付 1已支付 ...") @RequestParam(required = false) Integer status) {
        return Result.success(orderService.listMyOrders(pageNum, pageSize, status));
    }

    @Operation(summary = "取消订单")
    @PostMapping("/cancel/{orderNo}")
    @OperLog(module = "订单管理", operation = "取消订单")
    public Result<Void> cancelOrder(
            @Parameter(description = "订单号") @PathVariable String orderNo) {
        orderService.cancelOrder(orderNo);
        return Result.success();
    }

    @Operation(summary = "确认收货")
    @PostMapping("/confirm/{orderNo}")
    @OperLog(module = "订单管理", operation = "确认收货")
    public Result<Void> confirmReceive(
            @Parameter(description = "订单号") @PathVariable String orderNo) {
        orderService.confirmReceive(orderNo);
        return Result.success();
    }
}
