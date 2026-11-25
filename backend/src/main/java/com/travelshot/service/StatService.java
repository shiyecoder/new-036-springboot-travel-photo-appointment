package com.travelshot.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.travelshot.entity.PhotoPackage;
import com.travelshot.entity.Photographer;
import com.travelshot.entity.RetouchTask;
import com.travelshot.entity.ShootOrder;
import com.travelshot.entity.SysNotice;
import com.travelshot.entity.SysUser;
import com.travelshot.mapper.PhotoPackageMapper;
import com.travelshot.mapper.PhotographerMapper;
import com.travelshot.mapper.RetouchTaskMapper;
import com.travelshot.mapper.ShootOrderMapper;
import com.travelshot.mapper.SysNoticeMapper;
import com.travelshot.mapper.SysUserMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 统计：工作台 KPI + 6 个图表（整页一屏）、统计分析页、门户首页数据。
 * 所有数字都从库里现算，不写死。
 */
@Service
public class StatService {

    private static final DateTimeFormatter MD = DateTimeFormatter.ofPattern("MM-dd");

    private final ShootOrderMapper orderMapper;
    private final RetouchTaskMapper taskMapper;
    private final PhotoPackageMapper packageMapper;
    private final PhotographerMapper photographerMapper;
    private final SysUserMapper userMapper;
    private final SysNoticeMapper noticeMapper;

    public StatService(ShootOrderMapper orderMapper, RetouchTaskMapper taskMapper,
                       PhotoPackageMapper packageMapper, PhotographerMapper photographerMapper,
                       SysUserMapper userMapper, SysNoticeMapper noticeMapper) {
        this.orderMapper = orderMapper;
        this.taskMapper = taskMapper;
        this.packageMapper = packageMapper;
        this.photographerMapper = photographerMapper;
        this.userMapper = userMapper;
        this.noticeMapper = noticeMapper;
    }

    /** 店长工作台 */
    public Map<String, Object> dashboard() {
        List<ShootOrder> all = orderMapper.selectList(Wrappers.<ShootOrder>lambdaQuery());
        List<RetouchTask> tasks = taskMapper.selectList(Wrappers.<RetouchTask>lambdaQuery());
        YearMonth ym = YearMonth.now();
        int monthOrders = 0, monthDeliver = 0, pendingRetouch = 0, pendingRework = 0, delivering = 0;
        for (ShootOrder o : all) {
            if (o.getCreateTime() != null && YearMonth.from(o.getCreateTime()).equals(ym)) {
                monthOrders++;
            }
            if (o.getStatus() != null && o.getStatus() == 4
                    && o.getDeliverTime() != null && YearMonth.from(o.getDeliverTime()).equals(ym)) {
                monthDeliver++;
            }
        }
        for (RetouchTask t : tasks) {
            if (t.getStatus() != null && (t.getStatus() == 0 || t.getStatus() == 1)) {
                pendingRetouch++;
            }
            if (t.getStatus() != null && t.getStatus() == 4) {
                pendingRework++;
            }
        }
        // 修片准时率：已确认任务中「提交时间 - 领取时间」<= 7 天
        int done = 0, onTime = 0;
        for (RetouchTask t : tasks) {
            if (t.getStatus() != null && t.getStatus() == 3 && t.getSubmitTime() != null && t.getClaimTime() != null) {
                done++;
                if (ChronoUnit.DAYS.between(t.getClaimTime(), t.getSubmitTime()) <= 7) {
                    onTime++;
                }
            }
        }
        int rate = done == 0 ? 100 : (int) Math.round(onTime * 100.0 / done);

        Map<String, Object> kpi = new LinkedHashMap<>();
        kpi.put("monthOrders", monthOrders);
        kpi.put("pendingRetouch", pendingRetouch);
        kpi.put("monthDeliver", monthDeliver);
        kpi.put("pendingRework", pendingRework);
        kpi.put("onTimeRate", rate);
        kpi.put("delivering", delivering);

        Map<String, Object> charts = new LinkedHashMap<>();
        charts.put("weekBookings", series(last7DaysOrderCount(all)));
        charts.put("packageShare", packageShare(all));
        charts.put("cityDist", cityDist(all));
        charts.put("reworkReason", reworkReason(tasks));
        charts.put("cycleTrend", cycleTrend(all));
        charts.put("statusDist", statusDist(all));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("kpi", kpi);
        out.put("charts", charts);
        return out;
    }

    /** 统计分析页 */
    public Map<String, Object> overview() {
        List<ShootOrder> all = orderMapper.selectList(Wrappers.<ShootOrder>lambdaQuery());
        int total = all.size();
        int finished = 0;
        BigDecimal amountSum = BigDecimal.ZERO;
        for (ShootOrder o : all) {
            if (o.getStatus() != null && o.getStatus() == 4) {
                finished++;
            }
            amountSum = amountSum.add(o.getAmount() == null ? BigDecimal.ZERO : o.getAmount());
        }
        BigDecimal avg = total == 0 ? BigDecimal.ZERO
                : amountSum.divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);

        long extraOrders = taskMapper.selectList(Wrappers.<RetouchTask>lambdaQuery()).stream()
                .filter(t -> t.getPhotoCount() != null && t.getReworkCount() != null).count();
        long reworkTotal = 0;
        for (RetouchTask t : taskMapper.selectList(Wrappers.<RetouchTask>lambdaQuery())) {
            reworkTotal += t.getReworkCount() == null ? 0 : t.getReworkCount();
        }

        Map<String, Object> kpi = new LinkedHashMap<>();
        kpi.put("totalOrders", total);
        kpi.put("finished", finished);
        kpi.put("avgAmount", avg);
        kpi.put("extraOrders", extraOrders);
        kpi.put("reworkTotal", reworkTotal);
        kpi.put("conversion", total == 0 ? 0 : Math.round(finished * 100.0 / total));

        Map<String, Object> charts = new LinkedHashMap<>();
        charts.put("monthRevenue", monthRevenue(all));
        charts.put("photoRank", photographerRank(all));
        charts.put("priceBand", priceBand());
        charts.put("onTime", onTimeTrend());
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("kpi", kpi);
        out.put("charts", charts);
        return out;
    }

    /** 门户首页：热门套餐 + 城市 + 公告 */
    public Map<String, Object> home() {
        List<PhotoPackage> hot = packageMapper.selectList(Wrappers.<PhotoPackage>lambdaQuery()
                .eq(PhotoPackage::getStatus, 1).orderByAsc(PhotoPackage::getPrice).last("limit 3"));
        List<Map<String, Object>> packages = new ArrayList<>();
        for (PhotoPackage p : hot) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.getId());
            m.put("name", p.getName());
            m.put("city", p.getCity());
            m.put("days", p.getDays());
            m.put("price", p.getPrice());
            m.put("refinedCount", p.getRefinedCount());
            m.put("coverImage", p.getCoverImage());
            m.put("style", p.getStyle());
            packages.add(m);
        }
        List<Photographer> pgs = photographerMapper.selectList(Wrappers.<Photographer>lambdaQuery()
                .eq(Photographer::getStatus, 1));
        List<Map<String, Object>> cities = new ArrayList<>();
        Map<String, Integer> cmap = new LinkedHashMap<>();
        for (Photographer p : pgs) {
            cmap.merge(p.getCity(), 1, Integer::sum);
        }
        for (Map.Entry<String, Integer> e : cmap.entrySet()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("city", e.getKey());
            m.put("photographers", e.getValue());
            cities.add(m);
        }
        List<SysNotice> notices = noticeMapper.selectList(Wrappers.<SysNotice>lambdaQuery()
                .eq(SysNotice::getPublishStatus, 1)
                .orderByDesc(SysNotice::getPublishAt).last("limit 3"));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("packages", packages);
        out.put("cities", cities);
        out.put("photographers", pgs.size());
        out.put("notices", notices);
        return out;
    }

    // ---------------------------------------------------------------- 图表数据

    private Map<String, Object> series(List<Integer> values) {
        List<String> labels = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = 6; i >= 0; i--) {
            labels.add(today.minusDays(i).format(MD));
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("labels", labels);
        m.put("values", values);
        return m;
    }

    private List<Integer> last7DaysOrderCount(List<ShootOrder> all) {
        List<Integer> out = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            int c = 0;
            for (ShootOrder o : all) {
                if (o.getCreateTime() != null && o.getCreateTime().toLocalDate().equals(d)) {
                    c++;
                }
            }
            out.add(c);
        }
        return out;
    }

    private Map<String, Object> packageShare(List<ShootOrder> all) {
        Map<Long, Integer> count = new LinkedHashMap<>();
        for (ShootOrder o : all) {
            if (o.getStatus() != null && o.getStatus() == 5) {
                continue;
            }
            count.merge(o.getPackageId(), 1, Integer::sum);
        }
        List<Map.Entry<Long, Integer>> list = new ArrayList<>(count.entrySet());
        list.sort((a, b) -> b.getValue() - a.getValue());
        List<String> labels = new ArrayList<>();
        List<Integer> values = new ArrayList<>();
        int other = 0;
        for (int i = 0; i < list.size(); i++) {
            PhotoPackage p = packageMapper.selectById(list.get(i).getKey());
            if (i < 3) {
                labels.add(p == null ? "其他" : p.getName());
                values.add(list.get(i).getValue());
            } else {
                other += list.get(i).getValue();
            }
        }
        if (other > 0) {
            labels.add("其他套餐");
            values.add(other);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("labels", labels);
        m.put("values", values);
        return m;
    }

    private Map<String, Object> cityDist(List<ShootOrder> all) {
        Map<String, Integer> count = new LinkedHashMap<>();
        for (ShootOrder o : all) {
            if (o.getStatus() != null && o.getStatus() == 5) {
                continue;
            }
            count.merge(o.getCity() == null ? "未填" : o.getCity(), 1, Integer::sum);
        }
        List<Map.Entry<String, Integer>> list = new ArrayList<>(count.entrySet());
        list.sort((a, b) -> b.getValue() - a.getValue());
        List<String> labels = new ArrayList<>();
        List<Integer> values = new ArrayList<>();
        for (int i = 0; i < Math.min(6, list.size()); i++) {
            labels.add(list.get(i).getKey());
            values.add(list.get(i).getValue());
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("labels", labels);
        m.put("values", values);
        return m;
    }

    private Map<String, Object> reworkReason(List<RetouchTask> tasks) {
        Map<String, Integer> count = new LinkedHashMap<>();
        for (RetouchTask t : tasks) {
            if (t.getReworkCount() == null || t.getReworkCount() == 0) {
                continue;
            }
            String r = t.getReworkReason();
            String key = "未填写";
            if (r != null && !r.isBlank()) {
                key = r.length() > 8 ? r.substring(0, 8) : r;
            }
            count.merge(key, t.getReworkCount(), Integer::sum);
        }
        List<Map.Entry<String, Integer>> list = new ArrayList<>(count.entrySet());
        list.sort((a, b) -> b.getValue() - a.getValue());
        List<String> labels = new ArrayList<>();
        List<Integer> values = new ArrayList<>();
        for (int i = 0; i < Math.min(4, list.size()); i++) {
            labels.add(list.get(i).getKey());
            values.add(list.get(i).getValue());
        }
        if (labels.isEmpty()) {
            labels.add("暂无返工");
            values.add(0);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("labels", labels);
        m.put("values", values);
        return m;
    }

    private Map<String, Object> cycleTrend(List<ShootOrder> all) {
        List<String> labels = new ArrayList<>();
        List<Integer> values = new ArrayList<>();
        YearMonth now = YearMonth.now();
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = now.minusMonths(i);
            labels.add(ym.getMonthValue() + "月");
            double sum = 0;
            int n = 0;
            for (ShootOrder o : all) {
                if (o.getDeliverTime() == null || o.getCreateTime() == null) {
                    continue;
                }
                if (YearMonth.from(o.getDeliverTime()).equals(ym)) {
                    sum += ChronoUnit.DAYS.between(o.getCreateTime().toLocalDate(),
                            o.getDeliverTime().toLocalDate());
                    n++;
                }
            }
            values.add(n == 0 ? 0 : (int) Math.round(sum / n));
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("labels", labels);
        m.put("values", values);
        return m;
    }

    private Map<String, Object> statusDist(List<ShootOrder> all) {
        int[] cnt = new int[6];
        for (ShootOrder o : all) {
            if (o.getStatus() != null && o.getStatus() >= 0 && o.getStatus() <= 5) {
                cnt[o.getStatus()]++;
            }
        }
        List<String> labels = new ArrayList<>();
        List<Integer> values = new ArrayList<>();
        String[] names = {"待拍摄", "已拍摄", "选片中", "修片中", "已交付", "已取消"};
        for (int i = 0; i < 6; i++) {
            if (cnt[i] > 0) {
                labels.add(names[i]);
                values.add(cnt[i]);
            }
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("labels", labels);
        m.put("values", values);
        return m;
    }

    private Map<String, Object> monthRevenue(List<ShootOrder> all) {
        List<String> labels = new ArrayList<>();
        List<BigDecimal> values = new ArrayList<>();
        YearMonth now = YearMonth.now();
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = now.minusMonths(i);
            labels.add(ym.getMonthValue() + "月");
            BigDecimal sum = BigDecimal.ZERO;
            for (ShootOrder o : all) {
                if (o.getCreateTime() != null && YearMonth.from(o.getCreateTime()).equals(ym)
                        && o.getStatus() != null && o.getStatus() != 5) {
                    sum = sum.add(o.getAmount() == null ? BigDecimal.ZERO : o.getAmount());
                }
            }
            values.add(sum.setScale(0, RoundingMode.HALF_UP));
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("labels", labels);
        m.put("values", values);
        return m;
    }

    private Map<String, Object> photographerRank(List<ShootOrder> all) {
        Map<Long, Integer> count = new LinkedHashMap<>();
        for (ShootOrder o : all) {
            if (o.getStatus() != null && o.getStatus() != 5) {
                count.merge(o.getPhotographerId(), 1, Integer::sum);
            }
        }
        List<Map.Entry<Long, Integer>> list = new ArrayList<>(count.entrySet());
        list.sort((a, b) -> b.getValue() - a.getValue());
        List<String> labels = new ArrayList<>();
        List<Integer> values = new ArrayList<>();
        for (int i = 0; i < Math.min(6, list.size()); i++) {
            Photographer p = photographerMapper.selectById(list.get(i).getKey());
            labels.add(p == null ? "—" : p.getName());
            values.add(list.get(i).getValue());
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("labels", labels);
        m.put("values", values);
        return m;
    }

    private Map<String, Object> priceBand() {
        List<PhotoPackage> list = packageMapper.selectList(Wrappers.<PhotoPackage>lambdaQuery()
                .eq(PhotoPackage::getStatus, 1));
        int[] band = new int[4];
        for (PhotoPackage p : list) {
            double v = p.getPrice() == null ? 0 : p.getPrice().doubleValue();
            if (v < 2000) {
                band[0]++;
            } else if (v < 3000) {
                band[1]++;
            } else if (v < 5000) {
                band[2]++;
            } else {
                band[3]++;
            }
        }
        List<String> labels = new ArrayList<>();
        List<Integer> values = new ArrayList<>();
        String[] names = {"2 千以下", "2-3 千", "3-5 千", "5 千以上"};
        for (int i = 0; i < 4; i++) {
            if (band[i] > 0) {
                labels.add(names[i]);
                values.add(band[i]);
            }
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("labels", labels);
        m.put("values", values);
        return m;
    }

    private Map<String, Object> onTimeTrend() {
        List<RetouchTask> tasks = taskMapper.selectList(Wrappers.<RetouchTask>lambdaQuery()
                .eq(RetouchTask::getStatus, 3));
        List<String> labels = new ArrayList<>();
        List<Integer> values = new ArrayList<>();
        YearMonth now = YearMonth.now();
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = now.minusMonths(i);
            labels.add(ym.getMonthValue() + "月");
            int n = 0, ok = 0;
            for (RetouchTask t : tasks) {
                if (t.getSubmitTime() == null || t.getClaimTime() == null) {
                    continue;
                }
                if (YearMonth.from(t.getSubmitTime()).equals(ym)) {
                    n++;
                    if (ChronoUnit.DAYS.between(t.getClaimTime(), t.getSubmitTime()) <= 7) {
                        ok++;
                    }
                }
            }
            values.add(n == 0 ? 0 : (int) Math.round(ok * 100.0 / n));
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("labels", labels);
        m.put("values", values);
        return m;
    }
}
