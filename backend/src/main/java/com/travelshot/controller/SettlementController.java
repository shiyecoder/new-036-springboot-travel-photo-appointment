package com.travelshot.controller;

import com.travelshot.common.LogOperation;
import com.travelshot.common.PageResult;
import com.travelshot.common.ParamUtil;
import com.travelshot.common.R;
import com.travelshot.common.RequireRole;
import com.travelshot.service.SettlementService;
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
 * 结算：按单计件，返工超次扣款自动计入。
 */
@RestController
@RequestMapping("/api/settlement")
@RequireRole({"manager"})
public class SettlementController {

    private final SettlementService settlementService;

    public SettlementController(SettlementService settlementService) {
        this.settlementService = settlementService;
    }

    @GetMapping("/page")
    public R<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "8") long size,
                                                   @RequestParam(required = false) String month,
                                                   @RequestParam(required = false) Integer status) {
        return R.ok(settlementService.page(page, Math.min(size, 100), month, status));
    }

    @GetMapping("/summary")
    public R<Map<String, Object>> summary(@RequestParam(required = false) String month) {
        return R.ok(settlementService.summary(month));
    }

    @PostMapping("/generate")
    @LogOperation(module = "结算管理", action = "生成账单")
    public R<Map<String, Object>> generate(@RequestBody Map<String, Object> body) {
        return R.ok(settlementService.generate(ParamUtil.str(body.get("month"))));
    }

    @PutMapping("/{id}/settle")
    @LogOperation(module = "结算管理", action = "确认结算")
    public R<Void> settle(@PathVariable Long id) {
        settlementService.settle(id);
        return R.ok();
    }
}
