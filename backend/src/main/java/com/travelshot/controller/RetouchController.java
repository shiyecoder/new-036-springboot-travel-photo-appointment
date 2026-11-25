package com.travelshot.controller;

import com.travelshot.common.LogOperation;
import com.travelshot.common.PageResult;
import com.travelshot.common.ParamUtil;
import com.travelshot.common.R;
import com.travelshot.common.RequireRole;
import com.travelshot.service.RetouchService;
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
 * 修片：派单、领取、上传成片、客户确认与返工。
 */
@RestController
@RequestMapping("/api/retouch")
public class RetouchController {

    private final RetouchService retouchService;

    public RetouchController(RetouchService retouchService) {
        this.retouchService = retouchService;
    }

    @GetMapping("/page")
    @RequireRole({"manager", "retoucher"})
    public R<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "8") long size,
                                                   @RequestParam(required = false) Integer status,
                                                   @RequestParam(required = false) Long retoucherId) {
        return R.ok(retouchService.page(page, Math.min(size, 100), status, retoucherId));
    }

    /** 修图师待办卡片 */
    @GetMapping("/mine")
    @RequireRole({"retoucher"})
    public R<List<Map<String, Object>>> mine() {
        return R.ok(retouchService.mine());
    }

    @PostMapping("/{id}/claim")
    @RequireRole({"retoucher"})
    @LogOperation(module = "修片任务", action = "领取任务")
    public R<Void> claim(@PathVariable Long id) {
        retouchService.claim(id);
        return R.ok();
    }

    @PutMapping("/{id}/assign")
    @RequireRole({"manager"})
    @LogOperation(module = "修片派单", action = "派单")
    public R<Void> assign(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        retouchService.assign(id, ParamUtil.longVal(body.get("retoucherId")));
        return R.ok();
    }

    @PutMapping("/{id}/upload")
    @RequireRole({"retoucher", "manager"})
    @LogOperation(module = "修片任务", action = "上传成片")
    public R<Void> upload(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        retouchService.upload(id, toStringList(body.get("photos")), toStringList(body.get("finalPhotos")));
        return R.ok();
    }

    @PutMapping("/{id}/confirm")
    @RequireRole({"customer", "manager"})
    @LogOperation(module = "交付", action = "确认成片")
    public R<Map<String, Object>> confirm(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Object pass = body.get("pass");
        boolean ok = pass instanceof Boolean ? (Boolean) pass : "true".equals(String.valueOf(pass));
        return R.ok(retouchService.confirm(id, ok, ParamUtil.str(body.get("reason"))));
    }

    private List<String> toStringList(Object raw) {
        List<String> out = new ArrayList<>();
        if (raw instanceof List) {
            for (Object o : (List<?>) raw) {
                if (o != null && !String.valueOf(o).isBlank()) {
                    out.add(String.valueOf(o));
                }
            }
        }
        return out;
    }
}
