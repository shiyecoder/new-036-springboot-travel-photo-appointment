package com.travelshot.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travelshot.common.BizException;
import com.travelshot.common.PageResult;
import com.travelshot.entity.RetouchTask;
import com.travelshot.entity.Settlement;
import com.travelshot.entity.ShootOrder;
import com.travelshot.entity.SysUser;
import com.travelshot.entity.Photographer;
import com.travelshot.mapper.PhotographerMapper;
import com.travelshot.mapper.RetouchTaskMapper;
import com.travelshot.mapper.SettlementMapper;
import com.travelshot.mapper.ShootOrderMapper;
import com.travelshot.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 结算：修图师按张计件（默认 25 元/张），摄影师按订单分成（默认 45%），
 * 返工超过 2 次的扣款从修图师账单里自动扣除。
 */
@Service
public class SettlementService {

    private static final BigDecimal RETOUCH_UNIT = new BigDecimal("25");
    private static final BigDecimal PHOTO_RATIO = new BigDecimal("0.45");

    private final SettlementMapper settlementMapper;
    private final RetouchTaskMapper taskMapper;
    private final ShootOrderMapper orderMapper;
    private final SysUserMapper userMapper;
    private final PhotographerMapper photographerMapper;

    public SettlementService(SettlementMapper settlementMapper, RetouchTaskMapper taskMapper,
                             ShootOrderMapper orderMapper, SysUserMapper userMapper,
                             PhotographerMapper photographerMapper) {
        this.settlementMapper = settlementMapper;
        this.taskMapper = taskMapper;
        this.orderMapper = orderMapper;
        this.userMapper = userMapper;
        this.photographerMapper = photographerMapper;
    }

    public PageResult<Map<String, Object>> page(long page, long size, String month, Integer status) {
        LambdaQueryWrapper<Settlement> w = Wrappers.<Settlement>lambdaQuery()
                .eq(month != null && !month.isBlank(), Settlement::getSettleMonth, month)
                .eq(status != null, Settlement::getStatus, status)
                .orderByDesc(Settlement::getSettleMonth).orderByAsc(Settlement::getId);
        Page<Settlement> p = settlementMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Settlement s : p.getRecords()) {
            rows.add(view(s));
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 顶部汇总：本月营收、分成、计件、加选与返工收入 */
    public Map<String, Object> summary(String month) {
        YearMonth ym = (month == null || month.isBlank()) ? YearMonth.now() : YearMonth.parse(month);
        List<ShootOrder> orders = orderMapper.selectList(Wrappers.<ShootOrder>lambdaQuery()
                .eq(ShootOrder::getStatus, 4)
                .between(ShootOrder::getDeliverTime, ym.atDay(1).atStartOfDay(),
                        ym.atEndOfMonth().atTime(23, 59, 59)));
        BigDecimal revenue = BigDecimal.ZERO;
        BigDecimal photoShare = BigDecimal.ZERO;
        int count = 0;
        for (ShootOrder o : orders) {
            revenue = revenue.add(o.getAmount() == null ? BigDecimal.ZERO : o.getAmount());
            photoShare = photoShare.add((o.getAmount() == null ? BigDecimal.ZERO : o.getAmount())
                    .multiply(PHOTO_RATIO));
            count++;
        }
        List<Settlement> list = settlementMapper.selectList(Wrappers.<Settlement>lambdaQuery()
                .eq(Settlement::getSettleMonth, ym.toString()));
        BigDecimal retouchPay = BigDecimal.ZERO;
        BigDecimal deduct = BigDecimal.ZERO;
        for (Settlement s : list) {
            if ("retoucher".equals(s.getTargetType())) {
                retouchPay = retouchPay.add(s.getAmount() == null ? BigDecimal.ZERO : s.getAmount());
                deduct = deduct.add(s.getReworkDeduct() == null ? BigDecimal.ZERO : s.getReworkDeduct());
            }
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("month", ym.toString());
        m.put("revenue", revenue.setScale(2, RoundingMode.HALF_UP));
        m.put("photoShare", photoShare.setScale(2, RoundingMode.HALF_UP));
        m.put("retouchPay", retouchPay.setScale(2, RoundingMode.HALF_UP));
        m.put("reworkDeduct", deduct.abs().setScale(2, RoundingMode.HALF_UP));
        m.put("orderCount", count);
        return m;
    }

    /** 生成某月账单：已存在则覆盖金额（幂等，可重复跑） */
    @Transactional
    public Map<String, Object> generate(String month) {
        if (month == null || month.isBlank()) {
            throw new BizException(400, "请选择结算月份");
        }
        YearMonth ym;
        try {
            ym = YearMonth.parse(month);
        } catch (Exception e) {
            throw new BizException(400, "月份格式应为 yyyy-MM");
        }
        LocalDateTime begin = ym.atDay(1).atStartOfDay();
        LocalDateTime end = ym.atEndOfMonth().atTime(23, 59, 59);

        // 修图师：已确认的修片任务按张计件
        Map<Long, int[]> stat = new LinkedHashMap<>();
        Map<Long, BigDecimal> deduct = new LinkedHashMap<>();
        List<RetouchTask> tasks = taskMapper.selectList(Wrappers.<RetouchTask>lambdaQuery()
                .eq(RetouchTask::getStatus, 3)
                .isNotNull(RetouchTask::getRetoucherId)
                .between(RetouchTask::getDeliverTime, begin, end));
        for (RetouchTask t : tasks) {
            int[] v = stat.computeIfAbsent(t.getRetoucherId(), k -> new int[]{0, 0});
            v[0]++;
            v[1] += t.getPhotoCount() == null ? 0 : t.getPhotoCount();
            BigDecimal fee = t.getReworkFee() == null ? BigDecimal.ZERO : t.getReworkFee();
            deduct.merge(t.getRetoucherId(), fee, BigDecimal::add);
        }
        int n = 0;
        for (Map.Entry<Long, int[]> e : stat.entrySet()) {
            SysUser u = userMapper.selectById(e.getKey());
            BigDecimal amount = RETOUCH_UNIT.multiply(BigDecimal.valueOf(e.getValue()[1]))
                    .subtract(deduct.getOrDefault(e.getKey(), BigDecimal.ZERO))
                    .setScale(2, RoundingMode.HALF_UP);
            upsert(month, e.getKey(), "retoucher",
                    u == null ? "—" : (u.getRealName() == null ? u.getUsername() : u.getRealName()),
                    e.getValue()[0], e.getValue()[1],
                    deduct.getOrDefault(e.getKey(), BigDecimal.ZERO).negate(), amount);
            n++;
        }

        // 摄影师：已交付订单按比例分成
        Map<Long, int[]> pgStat = new LinkedHashMap<>();
        Map<Long, BigDecimal> pgAmount = new LinkedHashMap<>();
        List<ShootOrder> orders = orderMapper.selectList(Wrappers.<ShootOrder>lambdaQuery()
                .eq(ShootOrder::getStatus, 4).between(ShootOrder::getDeliverTime, begin, end));
        for (ShootOrder o : orders) {
            int[] v = pgStat.computeIfAbsent(o.getPhotographerId(), k -> new int[]{0, 0});
            v[0]++;
            pgAmount.merge(o.getPhotographerId(),
                    (o.getAmount() == null ? BigDecimal.ZERO : o.getAmount()).multiply(PHOTO_RATIO),
                    BigDecimal::add);
        }
        for (Map.Entry<Long, int[]> e : pgStat.entrySet()) {
            Photographer p = photographerMapper.selectById(e.getKey());
            String name = p == null ? "—" : p.getName();
            upsert(month, e.getKey(), "photographer", name, e.getValue()[0], 0,
                    BigDecimal.ZERO, pgAmount.get(e.getKey()).setScale(2, RoundingMode.HALF_UP));
            n++;
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("month", month);
        out.put("rows", n);
        return out;
    }

    private void upsert(String month, Long targetId, String type, String name, int orderCount,
                        int photoCount, BigDecimal deduct, BigDecimal amount) {
        Settlement s = settlementMapper.selectOne(Wrappers.<Settlement>lambdaQuery()
                .eq(Settlement::getSettleMonth, month)
                .eq(Settlement::getTargetId, targetId)
                .eq(Settlement::getTargetType, type).last("limit 1"));
        boolean isNew = s == null;
        if (isNew) {
            s = new Settlement();
            s.setSettleMonth(month);
            s.setTargetId(targetId);
            s.setTargetType(type);
            s.setStatus(0);
        }
        s.setTargetName(name);
        s.setOrderCount(orderCount);
        s.setPhotoCount(photoCount);
        s.setReworkDeduct(deduct);
        s.setAmount(amount);
        if (isNew) {
            settlementMapper.insert(s);
        } else {
            settlementMapper.updateById(s);
        }
    }

    @Transactional
    public void settle(Long id) {
        Settlement s = settlementMapper.selectById(id);
        if (s == null) {
            throw new BizException(404, "账单不存在");
        }
        s.setStatus(1);
        settlementMapper.updateById(s);
    }

    public Map<String, Object> view(Settlement s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("settleMonth", s.getSettleMonth());
        m.put("targetId", s.getTargetId());
        m.put("targetType", s.getTargetType());
        m.put("targetName", s.getTargetName());
        m.put("orderCount", s.getOrderCount());
        m.put("photoCount", s.getPhotoCount());
        m.put("reworkDeduct", s.getReworkDeduct());
        m.put("amount", s.getAmount());
        m.put("status", s.getStatus());
        return m;
    }
}
