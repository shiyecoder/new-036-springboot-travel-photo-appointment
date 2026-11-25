package com.travelshot.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travelshot.common.BizException;
import com.travelshot.common.PageResult;
import com.travelshot.common.ParamUtil;
import com.travelshot.common.UserContext;
import com.travelshot.entity.Photographer;
import com.travelshot.entity.ShootSlot;
import com.travelshot.entity.SysUser;
import com.travelshot.mapper.PhotographerMapper;
import com.travelshot.mapper.ShootSlotMapper;
import com.travelshot.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 摄影师：人员与作品维护；摄影师登录后只能看到自己的排班与拍摄单。
 */
@Service
public class PhotographerService {

    private final PhotographerMapper photographerMapper;
    private final ShootSlotMapper slotMapper;
    private final SysUserMapper userMapper;

    public PhotographerService(PhotographerMapper photographerMapper, ShootSlotMapper slotMapper,
                               SysUserMapper userMapper) {
        this.photographerMapper = photographerMapper;
        this.slotMapper = slotMapper;
        this.userMapper = userMapper;
    }

    public PageResult<Map<String, Object>> page(long page, long size, String keyword, String city, Integer status) {
        LambdaQueryWrapper<Photographer> w = Wrappers.<Photographer>lambdaQuery()
                .like(keyword != null && !keyword.isBlank(), Photographer::getName, keyword)
                .eq(city != null && !city.isBlank(), Photographer::getCity, city)
                .eq(status != null, Photographer::getStatus, status)
                .orderByAsc(Photographer::getId);
        Page<Photographer> p = photographerMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        LocalDate today = LocalDate.now();
        LocalDate end = today.plusDays(30);
        for (Photographer x : p.getRecords()) {
            Map<String, Object> m = view(x);
            long free = slotMapper.selectCount(Wrappers.<ShootSlot>lambdaQuery()
                    .eq(ShootSlot::getPhotographerId, x.getId())
                    .eq(ShootSlot::getStatus, 0)
                    .between(ShootSlot::getShootDate, today, end));
            m.put("freeDays", free);
            rows.add(m);
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 门户：按城市取在职摄影师 */
    public List<Map<String, Object>> onDuty(String city) {
        List<Photographer> list = photographerMapper.selectList(Wrappers.<Photographer>lambdaQuery()
                .eq(Photographer::getStatus, 1)
                .eq(city != null && !city.isBlank(), Photographer::getCity, city)
                .orderByDesc(Photographer::getRating));
        List<Map<String, Object>> out = new ArrayList<>();
        for (Photographer x : list) {
            out.add(view(x));
        }
        return out;
    }

    /** 当前登录摄影师自己的档案（摄影师端「我的档期」页头用） */
    public Map<String, Object> mine() {
        Photographer x = getByUserId(UserContext.userId());
        if (x == null) {
            throw new BizException(404, "未找到你的摄影师档案，请联系店长");
        }
        return view(x);
    }

    public Map<String, Object> detail(Long id) {
        Photographer x = photographerMapper.selectById(id);
        if (x == null) {
            throw new BizException(404, "摄影师不存在");
        }
        return view(x);
    }

    public Photographer getByUserId(Long userId) {
        return photographerMapper.selectOne(Wrappers.<Photographer>lambdaQuery()
                .eq(Photographer::getUserId, userId).last("limit 1"));
    }

    public Map<String, Object> view(Photographer x) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", x.getId());
        m.put("userId", x.getUserId());
        m.put("name", x.getName());
        m.put("city", x.getCity());
        m.put("style", x.getStyle());
        m.put("works", x.getWorks());
        m.put("avatar", x.getAvatar());
        m.put("intro", x.getIntro());
        m.put("rating", x.getRating());
        m.put("status", x.getStatus());
        // 作品图拆成数组下发，前端直接渲染
        List<String> imgs = new ArrayList<>();
        if (x.getWorks() != null && !x.getWorks().isBlank()) {
            for (String s : x.getWorks().split(",")) {
                if (!s.isBlank()) {
                    imgs.add(s.trim());
                }
            }
        }
        m.put("workList", imgs);
        return m;
    }

    @Transactional
    public Long save(Map<String, Object> body) {
        Photographer x = new Photographer();
        fill(x, body);
        photographerMapper.insert(x);
        return x.getId();
    }

    @Transactional
    public void update(Long id, Map<String, Object> body) {
        Photographer x = photographerMapper.selectById(id);
        if (x == null) {
            throw new BizException(404, "摄影师不存在");
        }
        fill(x, body);
        x.setId(id);
        photographerMapper.updateById(x);
    }

    private void fill(Photographer x, Map<String, Object> body) {
        String name = ParamUtil.str(body.get("name"));
        if (name == null || name.isBlank()) {
            throw new BizException(400, "请填写摄影师姓名");
        }
        x.setName(name);
        x.setCity(ParamUtil.str(body.get("city")));
        x.setStyle(ParamUtil.str(body.get("style")));
        x.setWorks(ParamUtil.str(body.get("works")));
        x.setAvatar(ParamUtil.str(body.get("avatar")));
        x.setIntro(ParamUtil.str(body.get("intro")));
        String rating = ParamUtil.str(body.get("rating"));
        x.setRating(rating == null || rating.isBlank() ? new BigDecimal("5.00") : new BigDecimal(rating));
        x.setStatus(ParamUtil.intVal(body.get("status"), 1));
        Long userId = ParamUtil.longVal(body.get("userId"));
        if (userId != null) {
            SysUser u = userMapper.selectById(userId);
            if (u == null || !"photographer".equals(u.getRoleCode())) {
                throw new BizException(400, "关联账号必须是摄影师角色");
            }
            x.setUserId(userId);
        }
    }
}
