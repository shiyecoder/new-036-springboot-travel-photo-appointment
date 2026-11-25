package com.travelshot.controller;

import com.travelshot.common.LogOperation;
import com.travelshot.common.PageResult;
import com.travelshot.common.ParamUtil;
import com.travelshot.common.R;
import com.travelshot.common.RequireRole;
import com.travelshot.service.SelectionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 选片：客户提交勾选，店长审核加选。
 */
@RestController
@RequestMapping("/api/selection")
public class SelectionController {

    private final SelectionService selectionService;

    public SelectionController(SelectionService selectionService) {
        this.selectionService = selectionService;
    }

    @GetMapping("/page")
    @RequireRole({"manager"})
    public R<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "8") long size,
                                                   @RequestParam(required = false) Integer approveStatus,
                                                   @RequestParam(required = false) String keyword) {
        return R.ok(selectionService.page(page, Math.min(size, 100), approveStatus, keyword));
    }

    @GetMapping("/order/{orderId}")
    public R<Map<String, Object>> byOrder(@PathVariable Long orderId) {
        return R.ok(selectionService.byOrder(orderId));
    }

    @PostMapping
    @RequireRole({"customer", "manager"})
    @LogOperation(module = "选片", action = "提交选片")
    public R<Map<String, Object>> submit(@RequestBody Map<String, Object> body) {
        Long orderId = ParamUtil.longVal(body.get("orderId"));
        return R.ok(selectionService.submit(orderId,
                SelectionService.parseIds(body.get("selectedIds"))));
    }

    @PutMapping("/{id}/audit")
    @RequireRole({"manager"})
    @LogOperation(module = "选片审核", action = "审核加选")
    public R<Void> audit(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Object pass = body.get("pass");
        boolean ok = pass instanceof Boolean ? (Boolean) pass : "true".equals(String.valueOf(pass));
        selectionService.audit(id, ok, ParamUtil.str(body.get("reason")));
        return R.ok();
    }
}
