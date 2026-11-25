package com.travelshot.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travelshot.common.BizException;
import com.travelshot.common.PageResult;
import com.travelshot.common.ParamUtil;
import com.travelshot.entity.SysMenu;
import com.travelshot.entity.SysNotice;
import com.travelshot.entity.SysRole;
import com.travelshot.entity.SysRoleMenu;
import com.travelshot.entity.SysUser;
import com.travelshot.mapper.SysMenuMapper;
import com.travelshot.mapper.SysNoticeMapper;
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
 * 系统管理：用户、角色、菜单、为角色分配菜单、公告。
 * 菜单管理自身在导航中隐藏（AuthService.menus 过滤），但仍可在角色分配树里勾选。
 */
@Service
public class SystemService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysNoticeMapper noticeMapper;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public SystemService(SysUserMapper userMapper, SysRoleMapper roleMapper, SysMenuMapper menuMapper,
                         SysRoleMenuMapper roleMenuMapper, SysNoticeMapper noticeMapper) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.menuMapper = menuMapper;
        this.roleMenuMapper = roleMenuMapper;
        this.noticeMapper = noticeMapper;
    }

    // ---------------------------------------------------------------- 用户

    public PageResult<Map<String, Object>> userPage(long page, long size, String keyword, String roleCode,
                                                    Integer status) {
        LambdaQueryWrapper<SysUser> w = Wrappers.<SysUser>lambdaQuery()
                .and(keyword != null && !keyword.isBlank(), x -> x.like(SysUser::getUsername, keyword)
                        .or().like(SysUser::getRealName, keyword))
                .eq(roleCode != null && !roleCode.isBlank(), SysUser::getRoleCode, roleCode)
                .eq(status != null, SysUser::getStatus, status)
                .orderByDesc(SysUser::getId);
        Page<SysUser> p = userMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysUser u : p.getRecords()) {
            rows.add(userView(u));
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Transactional
    public Long saveUser(Map<String, Object> body) {
        String username = ParamUtil.str(body.get("username"));
        String password = ParamUtil.str(body.get("password"));
        if (username == null || username.isBlank()) {
            throw new BizException(400, "请填写登录账号");
        }
        if (password == null || password.length() < 6) {
            throw new BizException(400, "初始密码至少 6 位");
        }
        Long dup = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username));
        if (dup != null && dup > 0) {
            throw new BizException(400, "账号已存在");
        }
        SysUser u = new SysUser();
        u.setUsername(username.trim());
        u.setPassword(encoder.encode(password));
        u.setRealName(ParamUtil.str(body.get("realName")));
        u.setPhone(ParamUtil.str(body.get("phone")));
        u.setAvatar(ParamUtil.str(body.get("avatar")));
        u.setRoleCode(requireRole(ParamUtil.str(body.get("roleCode"))));
        u.setStatus(ParamUtil.intVal(body.get("status"), 1));
        userMapper.insert(u);
        return u.getId();
    }

    @Transactional
    public void updateUser(Long id, Map<String, Object> body) {
        SysUser u = userMapper.selectById(id);
        if (u == null) {
            throw new BizException(404, "账号不存在");
        }
        u.setRealName(ParamUtil.str(body.get("realName")));
        u.setPhone(ParamUtil.str(body.get("phone")));
        u.setAvatar(ParamUtil.str(body.get("avatar")));
        String role = ParamUtil.str(body.get("roleCode"));
        if (role != null && !role.isBlank()) {
            u.setRoleCode(requireRole(role));
        }
        String pwd = ParamUtil.str(body.get("password"));
        if (pwd != null && !pwd.isBlank()) {
            if (pwd.length() < 6) {
                throw new BizException(400, "密码至少 6 位");
            }
            u.setPassword(encoder.encode(pwd));
        }
        userMapper.updateById(u);
    }

    @Transactional
    public void toggleUser(Long id, Integer status) {
        SysUser exist = userMapper.selectById(id);
        if (exist == null) {
            throw new BizException(404, "账号不存在");
        }
        if ("admin".equals(exist.getUsername()) && status != null && status == 0) {
            throw new BizException(400, "内置管理员账号不可禁用");
        }
        SysUser u = new SysUser();
        u.setId(id);
        u.setStatus(status == null ? 0 : status);
        userMapper.updateById(u);
    }

    @Transactional
    public void removeUser(Long id) {
        SysUser u = userMapper.selectById(id);
        if (u == null) {
            return;
        }
        if ("admin".equals(u.getUsername())) {
            throw new BizException(400, "内置管理员账号不可删除");
        }
        userMapper.deleteById(id);
    }

    private String requireRole(String code) {
        if (code == null || code.isBlank()) {
            throw new BizException(400, "请选择角色");
        }
        Long c = roleMapper.selectCount(Wrappers.<SysRole>lambdaQuery().eq(SysRole::getCode, code));
        if (c == null || c == 0) {
            throw new BizException(400, "角色不存在：" + code);
        }
        return code;
    }

    private Map<String, Object> userView(SysUser u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("username", u.getUsername());
        m.put("realName", u.getRealName());
        m.put("phone", u.getPhone());
        m.put("avatar", u.getAvatar());
        m.put("roleCode", u.getRoleCode());
        m.put("status", u.getStatus());
        m.put("lastLoginAt", u.getLastLoginAt());
        m.put("createTime", u.getCreateTime());
        SysRole r = roleMapper.selectOne(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getCode, u.getRoleCode()).last("limit 1"));
        m.put("roleName", r == null ? u.getRoleCode() : r.getName());
        return m;
    }

    // ---------------------------------------------------------------- 角色

    public List<Map<String, Object>> roleList() {
        List<SysRole> list = roleMapper.selectList(Wrappers.<SysRole>lambdaQuery().orderByAsc(SysRole::getId));
        List<Map<String, Object>> out = new ArrayList<>();
        for (SysRole r : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("code", r.getCode());
            m.put("name", r.getName());
            m.put("permissions", r.getPermissions());
            m.put("remark", r.getRemark());
            m.put("createTime", r.getCreateTime());
            m.put("userCount", userMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                    .eq(SysUser::getRoleCode, r.getCode())));
            List<Long> menuIds = new ArrayList<>();
            for (SysRoleMenu x : roleMenuMapper.selectList(Wrappers.<SysRoleMenu>lambdaQuery()
                    .eq(SysRoleMenu::getRoleId, r.getId()))) {
                menuIds.add(x.getMenuId());
            }
            m.put("menuIds", menuIds);
            out.add(m);
        }
        return out;
    }

    @Transactional
    public Long saveRole(Map<String, Object> body) {
        String code = ParamUtil.str(body.get("code"));
        String name = ParamUtil.str(body.get("name"));
        if (code == null || code.isBlank() || name == null || name.isBlank()) {
            throw new BizException(400, "请填写角色编码与名称");
        }
        Long dup = roleMapper.selectCount(Wrappers.<SysRole>lambdaQuery().eq(SysRole::getCode, code));
        if (dup != null && dup > 0) {
            throw new BizException(400, "角色编码已存在");
        }
        SysRole r = new SysRole();
        r.setCode(code.trim());
        r.setName(name.trim());
        r.setPermissions(ParamUtil.str(body.get("permissions")));
        r.setRemark(ParamUtil.str(body.get("remark")));
        r.setCreateTime(LocalDateTime.now());
        roleMapper.insert(r);
        return r.getId();
    }

    @Transactional
    public void updateRole(Long id, Map<String, Object> body) {
        SysRole r = roleMapper.selectById(id);
        if (r == null) {
            throw new BizException(404, "角色不存在");
        }
        String name = ParamUtil.str(body.get("name"));
        if (name != null && !name.isBlank()) {
            r.setName(name);
        }
        if (body.containsKey("permissions")) {
            r.setPermissions(ParamUtil.str(body.get("permissions")));
        }
        r.setRemark(ParamUtil.str(body.get("remark")));
        roleMapper.updateById(r);
    }

    @Transactional
    public void removeRole(Long id) {
        SysRole r = roleMapper.selectById(id);
        if (r == null) {
            return;
        }
        if ("manager".equals(r.getCode())) {
            throw new BizException(400, "店长角色不可删除");
        }
        Long used = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getRoleCode, r.getCode()));
        if (used != null && used > 0) {
            throw new BizException(400, "该角色下还有 " + used + " 个账号，不能删除");
        }
        roleMenuMapper.delete(Wrappers.<SysRoleMenu>lambdaQuery().eq(SysRoleMenu::getRoleId, id));
        roleMapper.deleteById(id);
    }

    /** 为角色分配菜单：先清后插，保证幂等 */
    @Transactional
    public void assignMenus(Long roleId, List<Long> menuIds) {
        SysRole r = roleMapper.selectById(roleId);
        if (r == null) {
            throw new BizException(404, "角色不存在");
        }
        roleMenuMapper.delete(Wrappers.<SysRoleMenu>lambdaQuery().eq(SysRoleMenu::getRoleId, roleId));
        if (menuIds == null) {
            return;
        }
        for (Long mid : menuIds) {
            if (mid == null) {
                continue;
            }
            SysRoleMenu rm = new SysRoleMenu();
            rm.setRoleId(roleId);
            rm.setMenuId(mid);
            roleMenuMapper.insert(rm);
        }
    }

    // ---------------------------------------------------------------- 菜单

    public List<Map<String, Object>> menuList() {
        List<SysMenu> list = menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery()
                .orderByAsc(SysMenu::getSort));
        List<Map<String, Object>> out = new ArrayList<>();
        for (SysMenu m : list) {
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("id", m.getId());
            x.put("parentId", m.getParentId());
            x.put("name", m.getName());
            x.put("path", m.getPath());
            x.put("icon", m.getIcon());
            x.put("sort", m.getSort());
            x.put("visible", m.getVisible());
            out.add(x);
        }
        return out;
    }

    /** 菜单树：供「为角色分配菜单」的树形勾选 */
    public List<Map<String, Object>> menuTree() {
        List<Map<String, Object>> all = menuList();
        List<Map<String, Object>> roots = new ArrayList<>();
        for (Map<String, Object> m : all) {
            Long pid = (Long) m.get("parentId");
            if (pid == null || pid == 0) {
                m.put("children", new ArrayList<Map<String, Object>>());
                roots.add(m);
            }
        }
        for (Map<String, Object> m : all) {
            Long pid = (Long) m.get("parentId");
            if (pid != null && pid != 0) {
                for (Map<String, Object> r : roots) {
                    if (r.get("id").equals(pid)) {
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> ch = (List<Map<String, Object>>) r.get("children");
                        ch.add(m);
                        break;
                    }
                }
            }
        }
        return roots;
    }

    @Transactional
    public Long saveMenu(Map<String, Object> body) {
        String name = ParamUtil.str(body.get("name"));
        if (name == null || name.isBlank()) {
            throw new BizException(400, "请填写菜单名称");
        }
        SysMenu m = new SysMenu();
        m.setParentId(ParamUtil.longVal(body.get("parentId")) == null ? 0L : ParamUtil.longVal(body.get("parentId")));
        m.setName(name);
        m.setPath(ParamUtil.str(body.get("path")));
        m.setIcon(ParamUtil.str(body.get("icon")));
        m.setSort(ParamUtil.intVal(body.get("sort"), 99));
        m.setVisible(ParamUtil.intVal(body.get("visible"), 1));
        menuMapper.insert(m);
        return m.getId();
    }

    @Transactional
    public void updateMenu(Long id, Map<String, Object> body) {
        SysMenu m = menuMapper.selectById(id);
        if (m == null) {
            throw new BizException(404, "菜单不存在");
        }
        String name = ParamUtil.str(body.get("name"));
        if (name != null && !name.isBlank()) {
            m.setName(name);
        }
        if (body.containsKey("path")) {
            m.setPath(ParamUtil.str(body.get("path")));
        }
        if (body.containsKey("icon")) {
            m.setIcon(ParamUtil.str(body.get("icon")));
        }
        if (body.containsKey("sort")) {
            m.setSort(ParamUtil.intVal(body.get("sort"), m.getSort()));
        }
        if (body.containsKey("visible")) {
            m.setVisible(ParamUtil.intVal(body.get("visible"), m.getVisible()));
        }
        menuMapper.updateById(m);
    }

    @Transactional
    public void removeMenu(Long id) {
        Long child = menuMapper.selectCount(Wrappers.<SysMenu>lambdaQuery().eq(SysMenu::getParentId, id));
        if (child != null && child > 0) {
            throw new BizException(400, "请先删除该菜单下的子菜单");
        }
        menuMapper.deleteById(id);
        roleMenuMapper.delete(Wrappers.<SysRoleMenu>lambdaQuery().eq(SysRoleMenu::getMenuId, id));
    }

    // ---------------------------------------------------------------- 公告

    public PageResult<Map<String, Object>> noticePage(long page, long size, String keyword, Integer status) {
        LambdaQueryWrapper<SysNotice> w = Wrappers.<SysNotice>lambdaQuery()
                .like(keyword != null && !keyword.isBlank(), SysNotice::getTitle, keyword)
                .eq(status != null, SysNotice::getPublishStatus, status)
                .orderByDesc(SysNotice::getCreateTime);
        Page<SysNotice> p = noticeMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysNotice n : p.getRecords()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", n.getId());
            m.put("title", n.getTitle());
            m.put("content", n.getContent());
            m.put("targetRole", n.getTargetRole());
            m.put("publishStatus", n.getPublishStatus());
            m.put("publishAt", n.getPublishAt());
            m.put("createTime", n.getCreateTime());
            rows.add(m);
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Transactional
    public Long saveNotice(Map<String, Object> body) {
        String title = ParamUtil.str(body.get("title"));
        if (title == null || title.isBlank()) {
            throw new BizException(400, "请填写公告标题");
        }
        SysNotice n = new SysNotice();
        n.setTitle(title);
        n.setContent(ParamUtil.str(body.get("content")));
        n.setTargetRole(ParamUtil.str(body.get("targetRole")));
        n.setPublishStatus(ParamUtil.intVal(body.get("publishStatus"), 0));
        n.setPublishAt(n.getPublishStatus() == 1 ? LocalDateTime.now() : null);
        n.setCreateBy(null);
        noticeMapper.insert(n);
        return n.getId();
    }

    @Transactional
    public void updateNotice(Long id, Map<String, Object> body) {
        SysNotice n = noticeMapper.selectById(id);
        if (n == null) {
            throw new BizException(404, "公告不存在");
        }
        String title = ParamUtil.str(body.get("title"));
        if (title != null && !title.isBlank()) {
            n.setTitle(title);
        }
        n.setContent(ParamUtil.str(body.get("content")));
        if (body.containsKey("targetRole")) {
            n.setTargetRole(ParamUtil.str(body.get("targetRole")));
        }
        noticeMapper.updateById(n);
    }

    @Transactional
    public void toggleNotice(Long id, Integer status) {
        SysNotice n = noticeMapper.selectById(id);
        if (n == null) {
            throw new BizException(404, "公告不存在");
        }
        n.setPublishStatus(status == null ? 0 : status);
        if (status != null && status == 1) {
            n.setPublishAt(LocalDateTime.now());
        }
        noticeMapper.updateById(n);
    }

    @Transactional
    public void removeNotice(Long id) {
        noticeMapper.deleteById(id);
    }
}
