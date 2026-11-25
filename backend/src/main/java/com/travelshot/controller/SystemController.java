package com.travelshot.controller;

import com.travelshot.common.LogOperation;
import com.travelshot.common.PageResult;
import com.travelshot.common.R;
import com.travelshot.common.RequireRole;
import com.travelshot.service.SystemService;
import org.springframework.web.bind.annotation.DeleteMapping;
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
 * 系统管理：用户、角色、菜单、分配菜单、公告。
 */
@RestController
@RequestMapping("/api/system")
@RequireRole({"manager"})
public class SystemController {

    private final SystemService systemService;

    public SystemController(SystemService systemService) {
        this.systemService = systemService;
    }

    // ---------------- 用户
    @GetMapping("/user/list")
    public R<PageResult<Map<String, Object>>> userList(@RequestParam(defaultValue = "1") long page,
                                                       @RequestParam(defaultValue = "8") long size,
                                                       @RequestParam(required = false) String keyword,
                                                       @RequestParam(required = false) String roleCode,
                                                       @RequestParam(required = false) Integer status) {
        return R.ok(systemService.userPage(page, Math.min(size, 100), keyword, roleCode, status));
    }

    @PostMapping("/user")
    @LogOperation(module = "用户管理", action = "新增用户")
    public R<Long> saveUser(@RequestBody Map<String, Object> body) {
        return R.ok(systemService.saveUser(body));
    }

    @PutMapping("/user/{id}")
    @LogOperation(module = "用户管理", action = "编辑用户")
    public R<Void> updateUser(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        systemService.updateUser(id, body);
        return R.ok();
    }

    @PutMapping("/user/{id}/status")
    @LogOperation(module = "用户管理", action = "启用/禁用")
    public R<Void> toggleUser(@PathVariable Long id, @RequestParam Integer status) {
        systemService.toggleUser(id, status);
        return R.ok();
    }

    @DeleteMapping("/user/{id}")
    @LogOperation(module = "用户管理", action = "删除用户")
    public R<Void> removeUser(@PathVariable Long id) {
        systemService.removeUser(id);
        return R.ok();
    }

    // ---------------- 角色
    @GetMapping("/role/list")
    public R<List<Map<String, Object>>> roleList() {
        return R.ok(systemService.roleList());
    }

    @PostMapping("/role")
    @LogOperation(module = "角色管理", action = "新增角色")
    public R<Long> saveRole(@RequestBody Map<String, Object> body) {
        return R.ok(systemService.saveRole(body));
    }

    @PutMapping("/role/{id}")
    @LogOperation(module = "角色管理", action = "编辑角色")
    public R<Void> updateRole(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        systemService.updateRole(id, body);
        return R.ok();
    }

    @DeleteMapping("/role/{id}")
    @LogOperation(module = "角色管理", action = "删除角色")
    public R<Void> removeRole(@PathVariable Long id) {
        systemService.removeRole(id);
        return R.ok();
    }

    @PutMapping("/role/{id}/menus")
    @LogOperation(module = "角色管理", action = "分配菜单")
    public R<Void> assignMenus(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        systemService.assignMenus(id, com.travelshot.service.SelectionService.parseIds(body.get("menuIds")));
        return R.ok();
    }

    // ---------------- 菜单
    @GetMapping("/menu/list")
    public R<List<Map<String, Object>>> menuList() {
        return R.ok(systemService.menuList());
    }

    @GetMapping("/menu/tree")
    public R<List<Map<String, Object>>> menuTree() {
        return R.ok(systemService.menuTree());
    }

    @PostMapping("/menu")
    @LogOperation(module = "菜单管理", action = "新增菜单")
    public R<Long> saveMenu(@RequestBody Map<String, Object> body) {
        return R.ok(systemService.saveMenu(body));
    }

    @PutMapping("/menu/{id}")
    @LogOperation(module = "菜单管理", action = "编辑菜单")
    public R<Void> updateMenu(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        systemService.updateMenu(id, body);
        return R.ok();
    }

    @DeleteMapping("/menu/{id}")
    @LogOperation(module = "菜单管理", action = "删除菜单")
    public R<Void> removeMenu(@PathVariable Long id) {
        systemService.removeMenu(id);
        return R.ok();
    }

    // ---------------- 公告
    @GetMapping("/notice/list")
    public R<PageResult<Map<String, Object>>> noticeList(@RequestParam(defaultValue = "1") long page,
                                                         @RequestParam(defaultValue = "8") long size,
                                                         @RequestParam(required = false) String keyword,
                                                         @RequestParam(required = false) Integer status) {
        return R.ok(systemService.noticePage(page, Math.min(size, 100), keyword, status));
    }

    @PostMapping("/notice")
    @LogOperation(module = "公告管理", action = "发布公告")
    public R<Long> saveNotice(@RequestBody Map<String, Object> body) {
        return R.ok(systemService.saveNotice(body));
    }

    @PutMapping("/notice/{id}")
    @LogOperation(module = "公告管理", action = "编辑公告")
    public R<Void> updateNotice(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        systemService.updateNotice(id, body);
        return R.ok();
    }

    @PutMapping("/notice/{id}/status")
    @LogOperation(module = "公告管理", action = "上下线公告")
    public R<Void> toggleNotice(@PathVariable Long id, @RequestParam Integer status) {
        systemService.toggleNotice(id, status);
        return R.ok();
    }

    @DeleteMapping("/notice/{id}")
    @LogOperation(module = "公告管理", action = "删除公告")
    public R<Void> removeNotice(@PathVariable Long id) {
        systemService.removeNotice(id);
        return R.ok();
    }
}
