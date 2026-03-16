package com.mall.order.controller;

import com.mall.order.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 首页 & 系统状态
 */
@Tag(name = "系统", description = "系统状态")
@Controller
public class IndexController {

    /** 根路径 → 前端页面 */
    @GetMapping("/")
    public String index() {
        return "redirect:/index.html";
    }

    /** 系统状态接口 */
    @GetMapping("/status")
    @ResponseBody
    @Operation(summary = "系统状态", description = "返回系统基本信息")
    public Result<Map<String, Object>> status() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("name", "MallOrder - 高并发电商订单系统");
        info.put("version", "1.0.0");
        info.put("status", "running");
        info.put("doc", "/api/doc.html");
        return Result.success(info);
    }
}
