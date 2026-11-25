package com.travelshot.controller;

import com.travelshot.common.LogOperation;
import com.travelshot.common.PageResult;
import com.travelshot.common.R;
import com.travelshot.common.RequireRole;
import com.travelshot.service.PackageService;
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
 * 套餐：店长维护，客户浏览。
 */
@RestController
@RequestMapping("/api/package")
public class PackageController {

    private final PackageService packageService;

    public PackageController(PackageService packageService) {
        this.packageService = packageService;
    }

    @GetMapping("/page")
    public R<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "8") long size,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) String city,
                                                   @RequestParam(required = false) String style,
                                                   @RequestParam(required = false) Integer status) {
        return R.ok(packageService.page(page, Math.min(size, 100), keyword, city, style, status));
    }

    @GetMapping("/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        return R.ok(packageService.detail(id));
    }

    @PostMapping
    @RequireRole({"manager"})
    @LogOperation(module = "套餐管理", action = "新增套餐")
    public R<Long> save(@RequestBody Map<String, Object> body) {
        return R.ok(packageService.save(body));
    }

    @PutMapping("/{id}")
    @RequireRole({"manager"})
    @LogOperation(module = "套餐管理", action = "编辑套餐")
    public R<Void> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        packageService.update(id, body);
        return R.ok();
    }

    @PutMapping("/{id}/status")
    @RequireRole({"manager"})
    @LogOperation(module = "套餐管理", action = "上下架")
    public R<Void> toggle(@PathVariable Long id, @RequestParam Integer status) {
        packageService.toggle(id, status);
        return R.ok();
    }
}
