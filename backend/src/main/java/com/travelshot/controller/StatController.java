package com.travelshot.controller;

import com.travelshot.common.R;
import com.travelshot.common.RequireRole;
import com.travelshot.service.StatService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 统计：工作台、统计分析、门户首页。
 */
@RestController
@RequestMapping("/api/stat")
public class StatController {

    private final StatService statService;

    public StatController(StatService statService) {
        this.statService = statService;
    }

    @GetMapping("/dashboard")
    @RequireRole({"manager"})
    public R<Map<String, Object>> dashboard() {
        return R.ok(statService.dashboard());
    }

    @GetMapping("/overview")
    @RequireRole({"manager"})
    public R<Map<String, Object>> overview() {
        return R.ok(statService.overview());
    }

    @GetMapping("/home")
    public R<Map<String, Object>> home() {
        return R.ok(statService.home());
    }
}
