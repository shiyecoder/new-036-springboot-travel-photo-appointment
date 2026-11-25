package com.travelshot.controller;

import com.travelshot.common.LogOperation;
import com.travelshot.common.PageResult;
import com.travelshot.common.R;
import com.travelshot.common.RequireRole;
import com.travelshot.service.SlotService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 档期：店长维护全部，摄影师维护自己的，客户只读可约日期。
 */
@RestController
@RequestMapping("/api/slot")
public class SlotController {

    private final SlotService slotService;

    public SlotController(SlotService slotService) {
        this.slotService = slotService;
    }

    @GetMapping("/page")
    public R<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "8") long size,
                                                   @RequestParam(required = false) Long photographerId,
                                                   @RequestParam(required = false) Integer status,
                                                   @RequestParam(required = false) String month) {
        return R.ok(slotService.page(page, Math.min(size, 100), photographerId, status, month));
    }

    @GetMapping("/mine")
    @RequireRole({"photographer"})
    public R<PageResult<Map<String, Object>>> mine(@RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "8") long size,
                                                   @RequestParam(required = false) Integer status,
                                                   @RequestParam(required = false) String month) {
        return R.ok(slotService.mine(page, Math.min(size, 100), status, month));
    }

    @GetMapping("/calendar")
    public R<List<Map<String, Object>>> calendar(@RequestParam Long photographerId,
                                                 @RequestParam(required = false) String month) {
        return R.ok(slotService.calendar(photographerId, month));
    }

    @GetMapping("/free")
    public R<List<String>> free(@RequestParam Long photographerId,
                                @RequestParam(required = false) String month) {
        return R.ok(slotService.freeDates(photographerId, month));
    }

    @PostMapping("/batch")
    @RequireRole({"manager"})
    @LogOperation(module = "档期管理", action = "批量生成档期")
    public R<Map<String, Object>> batch(@RequestBody Map<String, Object> body) {
        return R.ok(slotService.batch(com.travelshot.common.ParamUtil.longVal(body.get("photographerId")),
                com.travelshot.common.ParamUtil.str(body.get("from")),
                com.travelshot.common.ParamUtil.str(body.get("to")),
                com.travelshot.common.ParamUtil.intVal(body.get("status"), 0)));
    }

    @PutMapping("/{id}/status")
    @RequireRole({"manager", "photographer"})
    @LogOperation(module = "档期管理", action = "修改档期状态")
    public R<Void> setStatus(@PathVariable Long id, @RequestParam Integer status) {
        slotService.setStatus(id, status);
        return R.ok();
    }
}
