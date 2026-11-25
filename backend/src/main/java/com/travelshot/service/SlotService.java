package com.travelshot.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travelshot.common.BizException;
import com.travelshot.common.PageResult;
import com.travelshot.common.ParamUtil;
import com.travelshot.common.UserContext;
import com.travelshot.entity.Photographer;
import com.travelshot.entity.ShootOrder;
import com.travelshot.entity.ShootSlot;
import com.travelshot.entity.SysUser;
import com.travelshot.mapper.PhotographerMapper;
import com.travelshot.mapper.ShootOrderMapper;
import com.travelshot.mapper.ShootSlotMapper;
import com.travelshot.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 档期：按天占用。核心规则——定金支付后 status 置 1 并写 order_id，
 * 之后任何订单都不能再占用同一天（见 shoot_order 创建逻辑与 setStatus 校验）。
 */
@Service
public class SlotService {

    private final ShootSlotMapper slotMapper;
    private final PhotographerMapper photographerMapper;
    private final ShootOrderMapper orderMapper;
    private final SysUserMapper userMapper;

    public SlotService(ShootSlotMapper slotMapper, PhotographerMapper photographerMapper,
                       ShootOrderMapper orderMapper, SysUserMapper userMapper) {
        this.slotMapper = slotMapper;
        this.photographerMapper = photographerMapper;
        this.orderMapper = orderMapper;
        this.userMapper = userMapper;
    }

    public PageResult<Map<String, Object>> page(long page, long size, Long photographerId, Integer status,
                                                String month) {
        LambdaQueryWrapper<ShootSlot> w = Wrappers.<ShootSlot>lambdaQuery()
                .eq(photographerId != null, ShootSlot::getPhotographerId, photographerId)
                .eq(status != null, ShootSlot::getStatus, status);
        if (month != null && !month.isBlank()) {
            YearMonth ym = YearMonth.parse(month);
            w.between(ShootSlot::getShootDate, ym.atDay(1), ym.atEndOfMonth());
        }
        w.orderByAsc(ShootSlot::getShootDate).orderByAsc(ShootSlot::getPhotographerId);
        Page<ShootSlot> p = slotMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (ShootSlot s : p.getRecords()) {
            rows.add(view(s));
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 摄影师端：只看自己的档期 */
    public PageResult<Map<String, Object>> mine(long page, long size, Integer status, String month) {
        Photographer me = photographerMapper.selectOne(Wrappers.<Photographer>lambdaQuery()
                .eq(Photographer::getUserId, UserContext.userId()).last("limit 1"));
        if (me == null) {
            throw new BizException(404, "未找到你的摄影师档案");
        }
        return page(page, size, me.getId(), status, month);
    }

    /**
     * 月历数据：一个月内每天的档期状态。
     * 没有排班记录的日期返回 null 状态（前端渲染为「未排」）。
     */
    public List<Map<String, Object>> calendar(Long photographerId, String month) {
        if (photographerId == null) {
            throw new BizException(400, "请选择摄影师");
        }
        YearMonth ym = (month == null || month.isBlank()) ? YearMonth.now() : YearMonth.parse(month);
        List<ShootSlot> list = slotMapper.selectList(Wrappers.<ShootSlot>lambdaQuery()
                .eq(ShootSlot::getPhotographerId, photographerId)
                .between(ShootSlot::getShootDate, ym.atDay(1), ym.atEndOfMonth())
                .orderByAsc(ShootSlot::getShootDate));
        List<Map<String, Object>> out = new ArrayList<>();
        for (ShootSlot s : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("date", s.getShootDate());
            m.put("status", s.getStatus());
            m.put("orderId", s.getOrderId());
            ShootOrder o = s.getOrderId() == null ? null : orderMapper.selectById(s.getOrderId());
            m.put("orderNo", o == null ? null : o.getOrderNo());
            m.put("customerName", o == null ? null : customerName(o.getCustomerId()));
            out.add(m);
        }
        return out;
    }

    /** 门户：某摄影师某月可约的日期 */
    public List<String> freeDates(Long photographerId, String month) {
        YearMonth ym = (month == null || month.isBlank()) ? YearMonth.now() : YearMonth.parse(month);
        List<ShootSlot> list = slotMapper.selectList(Wrappers.<ShootSlot>lambdaQuery()
                .eq(ShootSlot::getPhotographerId, photographerId)
                .eq(ShootSlot::getStatus, 0)
                .ge(ShootSlot::getShootDate, LocalDate.now())
                .between(ShootSlot::getShootDate, ym.atDay(1), ym.atEndOfMonth())
                .orderByAsc(ShootSlot::getShootDate));
        List<String> out = new ArrayList<>();
        for (ShootSlot s : list) {
            out.add(s.getShootDate().toString());
        }
        return out;
    }

    /**
     * 批量生成档期：给某摄影师生成 [from, to] 区间内每天的排班。
     * 已存在的日期跳过，不覆盖（避免把已锁定档期刷回可约）。
     */
    @Transactional
    public Map<String, Object> batch(Long photographerId, String from, String to, Integer status) {
        if (photographerId == null) {
            throw new BizException(400, "请选择摄影师");
        }
        if (photographerMapper.selectById(photographerId) == null) {
            throw new BizException(404, "摄影师不存在");
        }
        LocalDate begin = ParamUtil.date(from);
        LocalDate end = ParamUtil.date(to);
        if (begin == null || end == null || end.isBefore(begin)) {
            throw new BizException(400, "请选择正确的日期区间");
        }
        if (begin.plusDays(120).isBefore(end)) {
            throw new BizException(400, "单次最多生成 120 天档期");
        }
        int created = 0, skipped = 0;
        for (LocalDate d = begin; !d.isAfter(end); d = d.plusDays(1)) {
            ShootSlot exist = slotMapper.selectOne(Wrappers.<ShootSlot>lambdaQuery()
                    .eq(ShootSlot::getPhotographerId, photographerId)
                    .eq(ShootSlot::getShootDate, d).last("limit 1"));
            if (exist != null) {
                skipped++;
                continue;
            }
            ShootSlot s = new ShootSlot();
            s.setPhotographerId(photographerId);
            s.setShootDate(d);
            s.setStatus(status == null ? 0 : status);
            slotMapper.insert(s);
            created++;
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("created", created);
        out.put("skipped", skipped);
        return out;
    }

    /**
     * 改档期状态：已被订单占用的档期不允许直接改成「可约」，
     * 必须先由店长取消订单或改派，否则会出现一天被两单占用。
     */
    @Transactional
    public void setStatus(Long id, Integer status) {
        ShootSlot s = slotMapper.selectById(id);
        if (s == null) {
            throw new BizException(404, "档期不存在");
        }
        // 摄影师只能改自己的档期
        if ("photographer".equals(UserContext.roleCode())) {
            Photographer me = photographerMapper.selectOne(Wrappers.<Photographer>lambdaQuery()
                    .eq(Photographer::getUserId, UserContext.userId()).last("limit 1"));
            if (me == null || !me.getId().equals(s.getPhotographerId())) {
                throw new BizException(403, "只能维护自己的档期");
            }
        }
        if (status != null && status == 0 && s.getOrderId() != null) {
            throw new BizException(400, "该档期已被订单占用，请先取消订单或改派摄影师");
        }
        if (status != null && status == 2 && s.getOrderId() != null) {
            throw new BizException(400, "该档期已被订单占用，不能停用");
        }
        s.setStatus(status == null ? 0 : status);
        slotMapper.updateById(s);
    }

    public Map<String, Object> view(ShootSlot s) {
        Photographer p = photographerMapper.selectById(s.getPhotographerId());
        ShootOrder o = s.getOrderId() == null ? null : orderMapper.selectById(s.getOrderId());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("photographerId", s.getPhotographerId());
        m.put("photographerName", p == null ? "—" : p.getName());
        m.put("shootDate", s.getShootDate());
        m.put("status", s.getStatus());
        m.put("orderId", s.getOrderId());
        m.put("orderNo", o == null ? null : o.getOrderNo());
        m.put("customerName", o == null ? null : customerName(o.getCustomerId()));
        m.put("city", p == null ? null : p.getCity());
        return m;
    }

    private String customerName(Long userId) {
        if (userId == null) {
            return null;
        }
        SysUser u = userMapper.selectById(userId);
        if (u == null) {
            return null;
        }
        return u.getRealName() == null ? u.getUsername() : u.getRealName();
    }
}
