package com.mall.order.controller;

import com.mall.order.annotation.OperLog;
import com.mall.order.annotation.RateLimit;
import com.mall.order.common.Result;
import com.mall.order.dto.SeckillRequestDTO;
import com.mall.order.service.SeckillService;
import com.mall.order.vo.SeckillActivityVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 秒杀接口
 */
@Tag(name = "秒杀抢购", description = "秒杀活动/抢购")
@RestController
@RequestMapping("/seckill")
@RequiredArgsConstructor
public class SeckillController {

    private final SeckillService seckillService;

    @Operation(summary = "获取秒杀活动列表")
    @GetMapping("/list")
    public Result<List<SeckillActivityVO>> listActivities() {
        return Result.success(seckillService.listActivities());
    }

    @Operation(summary = "获取秒杀活动详情")
    @GetMapping("/detail/{activityId}")
    public Result<SeckillActivityVO> getActivityDetail(
            @Parameter(description = "活动ID") @PathVariable Long activityId) {
        return Result.success(seckillService.getActivityDetail(activityId));
    }

    @Operation(summary = "执行秒杀", description = "Redis预减库存 + 分布式锁 + 乐观锁, 三重防超卖")
    @PostMapping("/do")
    @OperLog(module = "秒杀", operation = "执行秒杀")
    @RateLimit(count = 10, period = 1) // 每秒最多10次
    public Result<String> doSeckill(@Valid @RequestBody SeckillRequestDTO dto) {
        String orderNo = seckillService.doSeckill(dto);
        return Result.success("秒杀成功", orderNo);
    }

    @Operation(summary = "预热秒杀库存", description = "管理员操作, 将库存加载到Redis")
    @PostMapping("/warmup/{activityId}")
    @OperLog(module = "秒杀", operation = "库存预热")
    public Result<Void> warmUp(
            @Parameter(description = "活动ID") @PathVariable Long activityId) {
        seckillService.warmUp(activityId);
        return Result.success();
    }
}
