package com.travelshot.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.travelshot.common.BizException;
import com.travelshot.common.JwtUtil;
import com.travelshot.common.ParamUtil;
import com.travelshot.common.TokenStore;
import com.travelshot.common.UserContext;
import com.travelshot.entity.SysMenu;
import com.travelshot.entity.SysRole;
import com.travelshot.entity.SysRoleMenu;
import com.travelshot.entity.SysUser;
import com.travelshot.mapper.SysMenuMapper;
import com.travelshot.mapper.SysRoleMapper;
import com.travelshot.mapper.SysRoleMenuMapper;
import com.travelshot.mapper.SysUserMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 认证与个人中心：登录签发 JWT、退出拉黑、资料与密码修改、按角色下发菜单。
 *
 * 四类角色：manager 店长（后台全量）、photographer 摄影师（后台，只看自己的档期与拍摄单）、
 * retoucher 修图师（后台，只看自己的修片任务）、customer 客户（门户）。
 */
@Service
public class AuthService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final JwtUtil jwtUtil;
    private final TokenStore tokenStore;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthService(SysUserMapper userMapper, SysRoleMapper roleMapper, SysMenuMapper menuMapper,
                       SysRoleMenuMapper roleMenuMapper, JwtUtil jwtUtil, TokenStore tokenStore) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.menuMapper = menuMapper;
        this.roleMenuMapper = roleMenuMapper;
        this.jwtUtil = jwtUtil;
        this.tokenStore = tokenStore;
    }

    /** 登录：账号密码校验 → 签发 JWT → 下发角色权限点 */
    public Map<String, Object> login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new BizException(400, "请输入账号与密码");
        }
        SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, username.trim()).last("limit 1"));
        if (user == null) {
            throw new BizException(400, "账号不存在");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException(403, "账号已被禁用，请联系店长");
        }
        if (!encoder.matches(password, user.getPassword())) {
            throw new BizException(400, "密码不正确");
        }
        // 记录最后登录时间（登录失败不写）
        SysUser patch = new SysUser();
        patch.setId(user.getId());
        patch.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(patch);

        SysRole role = roleOf(user.getRoleCode());
        List<String> perms = permsOf(role);
        String token = jwtUtil.create(user.getId(), user.getUsername(), user.getRoleCode());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", token);
        data.put("userInfo", userInfo(user, role));
        data.put("permissions", perms);
        return data;
    }

    public void logout(String token) {
        if (token != null) {
            tokenStore.blacklist(token, jwtUtil.remainSeconds(token));
        }
    }

    public Map<String, Object> profile() {
        SysUser user = userMapper.selectById(UserContext.userId());
        if (user == null) {
            throw new BizException(401, "账号不存在");
        }
        SysRole role = roleOf(user.getRoleCode());
        Map<String, Object> data = userInfo(user, role);
        data.put("permissions", permsOf(role));
        return data;
    }

    @Transactional
    public void updateProfile(Map<String, Object> body) {
        SysUser patch = new SysUser();
        patch.setId(UserContext.userId());
        patch.setRealName(ParamUtil.str(body.get("realName")));
        patch.setPhone(ParamUtil.str(body.get("phone")));
        String avatar = ParamUtil.str(body.get("avatar"));
        if (avatar != null && !avatar.isBlank()) {
            patch.setAvatar(avatar);
        }
        userMapper.updateById(patch);
    }

    @Transactional
    public void changePassword(String oldPassword, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new BizException(400, "新密码至少 6 位");
        }
        SysUser user = userMapper.selectById(UserContext.userId());
        if (user == null || !encoder.matches(oldPassword == null ? "" : oldPassword, user.getPassword())) {
            throw new BizException(400, "原密码不正确");
        }
        SysUser patch = new SysUser();
        patch.setId(user.getId());
        patch.setPassword(encoder.encode(newPassword));
        userMapper.updateById(patch);
    }

    /**
     * 按角色下发菜单：
     * - 客户走门户固定导航，返回空；
     * - 店长返回全部可见菜单；
     * - 摄影师 / 修图师按 sys_role_menu 授权返回。
     * 菜单管理中「菜单管理」自身节点不返回（硬性要求第 12 条）。
     */
    public List<Map<String, Object>> menus() {
        String role = UserContext.roleCode();
        if ("customer".equals(role)) {
            return new ArrayList<>();
        }
        List<SysMenu> all = menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery()
                .eq(SysMenu::getVisible, 1).orderByAsc(SysMenu::getSort));
        List<Long> allowed = new ArrayList<>();
        if ("manager".equals(role)) {
            for (SysMenu m : all) {
                allowed.add(m.getId());
            }
        } else {
            SysRole r = roleOf(role);
            if (r != null) {
                for (SysRoleMenu l : roleMenuMapper.selectList(Wrappers.<SysRoleMenu>lambdaQuery()
                        .eq(SysRoleMenu::getRoleId, r.getId()))) {
                    allowed.add(l.getMenuId());
                }
            }
        }
        // 只属于其他角色的菜单不下发：摄影师/修图师专页、以及「菜单管理」自身
        List<String> otherRolePaths = new ArrayList<>();
        otherRolePaths.add("/my-slots");
        otherRolePaths.add("/my-shoots");
        otherRolePaths.add("/my-tasks");
        List<Map<String, Object>> out = new ArrayList<>();
        for (SysMenu m : all) {
            if ("菜单管理".equals(m.getName())) {
                continue;
            }
            if ("manager".equals(role) && m.getPath() != null && otherRolePaths.contains(m.getPath())) {
                continue;
            }
            if (!allowed.contains(m.getId())) {
                continue;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", m.getId());
            row.put("name", m.getName());
            row.put("path", m.getPath());
            row.put("icon", m.getIcon());
            row.put("sort", m.getSort());
            out.add(row);
        }
        return out;
    }

    private SysRole roleOf(String code) {
        return roleMapper.selectOne(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getCode, code).last("limit 1"));
    }

    private List<String> permsOf(SysRole role) {
        List<String> perms = new ArrayList<>();
        if (role != null && role.getPermissions() != null && !role.getPermissions().isBlank()) {
            for (String s : role.getPermissions().replaceAll("[\\[\\]\"]", "").split(",")) {
                if (!s.isBlank()) {
                    perms.add(s.trim());
                }
            }
        }
        return perms;
    }

    private Map<String, Object> userInfo(SysUser user, SysRole role) {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("id", user.getId());
        info.put("username", user.getUsername());
        info.put("realName", user.getRealName());
        info.put("phone", user.getPhone());
        info.put("avatar", user.getAvatar());
        info.put("roleCode", user.getRoleCode());
        info.put("roleName", role == null ? user.getRoleCode() : role.getName());
        info.put("lastLoginAt", user.getLastLoginAt());
        return info;
    }
}
