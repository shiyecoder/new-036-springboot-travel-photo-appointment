package com.travelshot.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travelshot.common.BizException;
import com.travelshot.common.PageResult;
import com.travelshot.common.ParamUtil;
import com.travelshot.common.UserContext;
import com.travelshot.entity.PhotoPackage;
import com.travelshot.entity.RetouchTask;
import com.travelshot.entity.ShootOrder;
import com.travelshot.entity.SysUser;
import com.travelshot.mapper.PhotoPackageMapper;
import com.travelshot.mapper.RetouchTaskMapper;
import com.travelshot.mapper.ShootOrderMapper;
import com.travelshot.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 修片：派单、领取、上传成片、客户确认、返工。
 *
 * 业务规则：
 * 1) 客户未确认前，接口只下发带水印预览图（OrderService.taskView 统一处理）；
 * 2) 返工前 2 次免费，第 3 次起每次 50 元，费用累加写入 retouch_task.rework_fee；
 * 3) 客户确认后订单进入「已交付」，同时记录 deliver_time。
 */
@Service
public class RetouchService {

    private final RetouchTaskMapper taskMapper;
    private final ShootOrderMapper orderMapper;
    private final PhotoPackageMapper packageMapper;
    private final SysUserMapper userMapper;
    private final OrderService orderService;

    @Value("${app.biz.free-rework:2}")
    private int freeRework;

    @Value("${app.biz.rework-price:50}")
    private BigDecimal reworkPrice;

    public RetouchService(RetouchTaskMapper taskMapper, ShootOrderMapper orderMapper,
                          PhotoPackageMapper packageMapper, SysUserMapper userMapper,
                          OrderService orderService) {
        this.taskMapper = taskMapper;
        this.orderMapper = orderMapper;
        this.packageMapper = packageMapper;
        this.userMapper = userMapper;
        this.orderService = orderService;
    }

    /** 店长视角：全部任务；修图师视角：只看自己的 */
    public PageResult<Map<String, Object>> page(long page, long size, Integer status, Long retoucherId) {
        LambdaQueryWrapper<RetouchTask> w = Wrappers.<RetouchTask>lambdaQuery()
                .eq(status != null, RetouchTask::getStatus, status)
                .eq(retoucherId != null, RetouchTask::getRetoucherId, retoucherId)
                .orderByDesc(RetouchTask::getCreateTime);
        if ("retoucher".equals(UserContext.roleCode())) {
            w.and(x -> x.eq(RetouchTask::getRetoucherId, UserContext.userId())
                    .or().isNull(RetouchTask::getRetoucherId));
        }
        Page<RetouchTask> p = taskMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (RetouchTask t : p.getRecords()) {
            rows.add(view(t));
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 修图师工作台卡片：待领取 + 我名下未完成的 */
    public List<Map<String, Object>> mine() {
        List<RetouchTask> list = taskMapper.selectList(Wrappers.<RetouchTask>lambdaQuery()
                .and(x -> x.eq(RetouchTask::getRetoucherId, UserContext.userId())
                        .or().isNull(RetouchTask::getRetoucherId))
                .ne(RetouchTask::getStatus, 3)
                .orderByAsc(RetouchTask::getStatus)
                .orderByDesc(RetouchTask::getCreateTime));
        List<Map<String, Object>> out = new ArrayList<>();
        for (RetouchTask t : list) {
            out.add(view(t));
        }
        return out;
    }

    /** 修图师领取任务：已被他人领取则拒绝 */
    @Transactional
    public void claim(Long taskId) {
        RetouchTask t = taskMapper.selectById(taskId);
        assertTask(t);
        if (t.getRetoucherId() != null && !t.getRetoucherId().equals(UserContext.userId())) {
            throw new BizException(400, "该任务已被其他修图师领取");
        }
        if (t.getStatus() != null && t.getStatus() != 0) {
            throw new BizException(400, "该任务状态不是「待领取」");
        }
        t.setRetoucherId(UserContext.userId());
        t.setStatus(1);
        t.setClaimTime(LocalDateTime.now());
        taskMapper.updateById(t);
        markOrder(t.getOrderId(), 3);
    }

    /** 店长派单 */
    @Transactional
    public void assign(Long taskId, Long retoucherId) {
        if (retoucherId == null) {
            throw new BizException(400, "请选择修图师");
        }
        SysUser u = userMapper.selectById(retoucherId);
        if (u == null || !"retoucher".equals(u.getRoleCode())) {
            throw new BizException(400, "只能派给修图师角色的账号");
        }
        RetouchTask t = taskMapper.selectById(taskId);
        if (t == null) {
            throw new BizException(404, "修片任务不存在");
        }
        if (t.getStatus() != null && t.getStatus() >= 2) {
            throw new BizException(400, "任务已提交成片，不能再改派");
        }
        t.setRetoucherId(retoucherId);
        if (t.getStatus() == null || t.getStatus() == 0) {
            t.setStatus(1);
            t.setClaimTime(LocalDateTime.now());
        }
        taskMapper.updateById(t);
        markOrder(t.getOrderId(), 3);
    }

    /** 修图师上传成片（photos 为带水印预览，finalPhotos 为高清无水印，客户确认后才下发） */
    @Transactional
    public void upload(Long taskId, List<String> photos, List<String> finalPhotos) {
        RetouchTask t = taskMapper.selectById(taskId);
        assertTask(t);
        if (t.getRetoucherId() != null && !t.getRetoucherId().equals(UserContext.userId())
                && !"manager".equals(UserContext.roleCode())) {
            throw new BizException(403, "该任务不属于你");
        }
        if (photos == null || photos.isEmpty()) {
            throw new BizException(400, "请上传成片");
        }
        if (t.getStatus() != null && t.getStatus() == 3) {
            throw new BizException(400, "客户已确认，不能再修改成片");
        }
        t.setPhotos(join(photos));
        t.setFinalPhotos(join(finalPhotos == null || finalPhotos.isEmpty() ? photos : finalPhotos));
        t.setStatus(2);
        t.setSubmitTime(LocalDateTime.now());
        if (t.getRetoucherId() == null) {
            t.setRetoucherId(UserContext.userId());
        }
        taskMapper.updateById(t);
        markOrder(t.getOrderId(), 3);
    }

    /**
     * 客户确认成片。
     * pass=true → 已确认并交付；pass=false → 返工，返工次数 +1，超 2 次按 50 元/次计费。
     */
    @Transactional
    public Map<String, Object> confirm(Long taskId, boolean pass, String reason) {
        RetouchTask t = taskMapper.selectById(taskId);
        if (t == null) {
            throw new BizException(404, "修片任务不存在");
        }
        ShootOrder o = orderMapper.selectById(t.getOrderId());
        if (o == null) {
            throw new BizException(404, "订单不存在");
        }
        String role = UserContext.roleCode();
        if (!"manager".equals(role) && !o.getCustomerId().equals(UserContext.userId())) {
            throw new BizException(403, "只有下单客户可以确认成片");
        }
        if (t.getStatus() == null || t.getStatus() != 2) {
            throw new BizException(400, "当前不是「待确认」状态，无法确认");
        }
        Map<String, Object> out = new LinkedHashMap<>();
        if (pass) {
            t.setStatus(3);
            t.setDeliverTime(LocalDateTime.now());
            taskMapper.updateById(t);
            o.setStatus(4);
            o.setDeliverTime(LocalDateTime.now());
            orderMapper.updateById(o);
            out.put("delivered", true);
            out.put("reworkCount", t.getReworkCount());
        } else {
            int count = (t.getReworkCount() == null ? 0 : t.getReworkCount()) + 1;
            t.setReworkCount(count);
            t.setStatus(4);
            t.setReworkReason(reason == null || reason.isBlank() ? "客户对成片不满意" : reason);
            // 业务规则 3：超 2 次按每次 50 元
            int chargeable = Math.max(0, count - freeRework);
            t.setReworkFee(reworkPrice.multiply(BigDecimal.valueOf(chargeable)).setScale(2, RoundingMode.HALF_UP));
            taskMapper.updateById(t);
            o.setStatus(3);
            orderMapper.updateById(o);
            out.put("delivered", false);
            out.put("reworkCount", count);
            out.put("reworkFee", t.getReworkFee());
        }
        out.put("taskId", taskId);
        out.put("orderStatus", o.getStatus());
        return out;
    }

    public Map<String, Object> view(RetouchTask t) {
        ShootOrder o = orderMapper.selectById(t.getOrderId());
        PhotoPackage pkg = o == null ? null : packageMapper.selectById(o.getPackageId());
        SysUser cu = o == null ? null : userMapper.selectById(o.getCustomerId());
        Map<String, Object> m = orderService.taskView(t);
        m.put("orderNo", o == null ? "—" : o.getOrderNo());
        m.put("packageName", pkg == null ? "—" : pkg.getName());
        m.put("customerName", cu == null ? "—" : (cu.getRealName() == null ? cu.getUsername() : cu.getRealName()));
        m.put("shootDate", o == null ? null : o.getShootDate());
        m.put("city", o == null ? null : o.getCity());
        m.put("orderStatus", o == null ? null : o.getStatus());
        m.put("cover", pkg == null ? null : pkg.getCoverImage());
        return m;
    }

    private void markOrder(Long orderId, int status) {
        ShootOrder o = orderMapper.selectById(orderId);
        if (o == null) {
            return;
        }
        if (o.getStatus() == null || o.getStatus() < status) {
            o.setStatus(status);
            orderMapper.updateById(o);
        }
    }

    private void assertTask(RetouchTask t) {
        if (t == null) {
            throw new BizException(404, "修片任务不存在");
        }
    }

    private String join(List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (String s : list) {
            if (s == null || s.isBlank()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(",");
            }
            sb.append(s.trim());
        }
        return sb.toString();
    }
}
