package com.travelshot.controller;

import com.travelshot.common.R;
import com.travelshot.service.CommonService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 字典与公告：字典驱动前端下拉与状态标签，公告按角色过滤。
 */
@RestController
@RequestMapping("/api")
public class CommonController {

    private final CommonService commonService;

    public CommonController(CommonService commonService) {
        this.commonService = commonService;
    }

    @GetMapping("/dict/{type}")
    public R<List<Map<String, Object>>> dict(@PathVariable String type) {
        return R.ok(commonService.dict(type));
    }

    @GetMapping("/notice/list")
    public R<List<Map<String, Object>>> noticeList() {
        return R.ok(commonService.noticeForMe());
    }
}
