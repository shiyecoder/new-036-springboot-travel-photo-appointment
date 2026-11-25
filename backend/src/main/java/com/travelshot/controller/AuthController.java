package com.travelshot.controller;

import com.travelshot.common.LogOperation;
import com.travelshot.common.ParamUtil;
import com.travelshot.common.R;
import com.travelshot.service.AuthService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/**
 * 认证与个人中心接口：登录、退出、资料、改密、按角色下发菜单。
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public R<Map<String, Object>> login(@RequestBody Map<String, Object> body) {
        return R.ok(authService.login(ParamUtil.str(body.get("username")),
                ParamUtil.str(body.get("password"))));
    }

    @PostMapping("/logout")
    public R<Void> logout(HttpServletRequest request) {
        Object token = request.getAttribute("token");
        authService.logout(token == null ? null : String.valueOf(token));
        return R.ok();
    }

    @GetMapping("/profile")
    public R<Map<String, Object>> profile() {
        return R.ok(authService.profile());
    }

    @PutMapping("/profile")
    @LogOperation(module = "个人中心", action = "修改资料")
    public R<Void> updateProfile(@RequestBody Map<String, Object> body) {
        authService.updateProfile(body);
        return R.ok();
    }

    @PutMapping("/password")
    @LogOperation(module = "个人中心", action = "修改密码")
    public R<Void> changePassword(@RequestBody Map<String, Object> body) {
        authService.changePassword(ParamUtil.str(body.get("oldPassword")),
                ParamUtil.str(body.get("newPassword")));
        return R.ok();
    }

    @GetMapping("/menus")
    public R<List<Map<String, Object>>> menus() {
        return R.ok(authService.menus());
    }
}
