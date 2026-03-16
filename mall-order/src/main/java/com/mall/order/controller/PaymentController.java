package com.mall.order.controller;

import com.mall.order.annotation.OperLog;
import com.mall.order.common.Result;
import com.mall.order.dto.PaymentDTO;
import com.mall.order.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 支付接口
 */
@Tag(name = "支付管理", description = "支付/回调/查询")
@RestController
@RequestMapping("/payment")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @Operation(summary = "创建支付单")
    @PostMapping("/create")
    @OperLog(module = "支付", operation = "创建支付单")
    public Result<String> createPayment(@Valid @RequestBody PaymentDTO dto) {
        String paymentNo = paymentService.createPayment(dto);
        return Result.success("支付单创建成功", paymentNo);
    }

    @Operation(summary = "模拟支付回调", description = "真实项目由支付网关回调")
    @PostMapping("/callback")
    public Result<Void> paymentCallback(
            @Parameter(description = "支付流水号") @RequestParam String paymentNo,
            @Parameter(description = "是否成功") @RequestParam boolean success) {
        paymentService.paymentCallback(paymentNo, success);
        return Result.success();
    }

    @Operation(summary = "查询支付状态")
    @GetMapping("/status/{orderNo}")
    public Result<Integer> queryPaymentStatus(
            @Parameter(description = "订单号") @PathVariable String orderNo) {
        return Result.success(paymentService.queryPaymentStatus(orderNo));
    }
}
