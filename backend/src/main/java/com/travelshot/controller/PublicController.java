package com.travelshot.controller;

import com.travelshot.common.R;
import com.travelshot.service.CommonService;
import com.travelshot.service.PackageService;
import com.travelshot.service.PhotographerService;
import com.travelshot.service.SlotService;
import com.travelshot.service.StatService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 门户公共数据（不需要登录即可浏览）：套餐、摄影师、公告、首页统计、可约档期。
 */
@RestController
@RequestMapping("/api/public")
public class PublicController {

    private final PackageService packageService;
    private final PhotographerService photographerService;
    private final CommonService commonService;
    private final StatService statService;
    private final SlotService slotService;

    public PublicController(PackageService packageService, PhotographerService photographerService,
                            CommonService commonService, StatService statService, SlotService slotService) {
        this.packageService = packageService;
        this.photographerService = photographerService;
        this.commonService = commonService;
        this.statService = statService;
        this.slotService = slotService;
    }

    @GetMapping("/home")
    public R<Map<String, Object>> home() {
        return R.ok(statService.home());
    }

    @GetMapping("/packages")
    public R<List<Map<String, Object>>> packages(@RequestParam(required = false) String city,
                                                 @RequestParam(required = false) String style,
                                                 @RequestParam(required = false) String keyword) {
        return R.ok(packageService.onSale(city, style, keyword));
    }

    @GetMapping("/package-options")
    public R<Map<String, Object>> packageOptions() {
        return R.ok(packageService.options());
    }

    @GetMapping("/photographers")
    public R<List<Map<String, Object>>> photographers(@RequestParam(required = false) String city) {
        return R.ok(photographerService.onDuty(city));
    }

    @GetMapping("/notices")
    public R<List<Map<String, Object>>> notices() {
        return R.ok(commonService.noticeForCustomer());
    }

    @GetMapping("/slots/free")
    public R<List<String>> freeSlots(@RequestParam Long photographerId,
                                     @RequestParam(required = false) String month) {
        return R.ok(slotService.freeDates(photographerId, month));
    }
}
