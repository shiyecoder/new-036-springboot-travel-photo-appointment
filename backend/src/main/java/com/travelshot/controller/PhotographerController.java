package com.travelshot.controller;

import com.travelshot.common.LogOperation;
import com.travelshot.common.PageResult;
import com.travelshot.common.R;
import com.travelshot.common.RequireRole;
import com.travelshot.service.PhotographerService;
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
 * 摄影师：人员与作品维护；摄影师可读取自己的档案。
 */
@RestController
@RequestMapping("/api/photographer")
public class PhotographerController {

    private final PhotographerService photographerService;

    public PhotographerController(PhotographerService photographerService) {
        this.photographerService = photographerService;
    }

    @GetMapping("/page")
    public R<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "8") long size,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) String city,
                                                   @RequestParam(required = false) Integer status) {
        return R.ok(photographerService.page(page, Math.min(size, 100), keyword, city, status));
    }

    /** 当前登录摄影师的档案 */
    @GetMapping("/mine")
    public R<Map<String, Object>> mine() {
        return R.ok(photographerService.mine());
    }

    @GetMapping("/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        return R.ok(photographerService.detail(id));
    }

    @PostMapping
    @RequireRole({"manager"})
    @LogOperation(module = "摄影师管理", action = "新增摄影师")
    public R<Long> save(@RequestBody Map<String, Object> body) {
        return R.ok(photographerService.save(body));
    }

    @PutMapping("/{id}")
    @RequireRole({"manager"})
    @LogOperation(module = "摄影师管理", action = "编辑摄影师")
    public R<Void> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        photographerService.update(id, body);
        return R.ok();
    }
}
