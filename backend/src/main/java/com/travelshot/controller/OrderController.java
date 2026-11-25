package com.travelshot.controller;

import com.travelshot.common.LogOperation;
import com.travelshot.common.PageResult;
import com.travelshot.common.ParamUtil;
import com.travelshot.common.R;
import com.travelshot.common.RequireRole;
import com.travelshot.service.OrderService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 订单：下单锁定档期、摄影师上传原片、进度查询、取消。
 */
@RestController
@RequestMapping("/api/order")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/page")
    @RequireRole({"manager", "photographer"})
    public R<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "8") long size,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) Integer status,
                                                   @RequestParam(required = false) Long photographerId) {
        return R.ok(orderService.page(page, Math.min(size, 100), keyword, status, photographerId));
    }

    @GetMapping("/my")
    @RequireRole({"customer"})
    public R<PageResult<Map<String, Object>>> mine(@RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "10") long size,
                                                   @RequestParam(required = false) Integer status) {
        return R.ok(orderService.mine(page, Math.min(size, 100), status));
    }

    @GetMapping("/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        return R.ok(orderService.detail(id));
    }

    @GetMapping("/{id}/progress")
    public R<Map<String, Object>> progress(@PathVariable Long id) {
        return R.ok(orderService.progress(id));
    }

    @PostMapping
    @RequireRole({"customer", "manager"})
    @LogOperation(module = "订单", action = "创建订单")
    public R<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        return R.ok(orderService.create(body));
    }

    @PutMapping("/{id}/cancel")
    @LogOperation(module = "订单", action = "取消订单")
    public R<Void> cancel(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        orderService.cancel(id, body == null ? null : ParamUtil.str(body.get("reason")));
        return R.ok();
    }

    /** 摄影师上传原片（先走 /api/file/upload 拿地址，再统一提交） */
    @PostMapping("/{id}/originals")
    @RequireRole({"photographer", "manager"})
    @LogOperation(module = "拍摄", action = "上传原片")
    public R<Map<String, Object>> uploadOriginals(@PathVariable Long id,
                                                  @RequestBody Map<String, Object> body) {
        List<String> photos = new ArrayList<>();
        Object raw = body.get("photos");
        if (raw instanceof List) {
            for (Object o : (List<?>) raw) {
                if (o != null) {
                    photos.add(String.valueOf(o));
                }
            }
        }
        return R.ok(orderService.uploadOriginals(id, photos));
    }

    @GetMapping("/{id}/originals")
    public R<List<Map<String, Object>>> originals(@PathVariable Long id) {
        return R.ok(orderService.originals(id));
    }
}
