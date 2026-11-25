package com.travelshot.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travelshot.common.BizException;
import com.travelshot.common.PageResult;
import com.travelshot.common.ParamUtil;
import com.travelshot.common.UserContext;
import com.travelshot.entity.OriginalPhoto;
import com.travelshot.entity.PhotoPackage;
import com.travelshot.entity.PhotoSelection;
import com.travelshot.entity.RetouchTask;
import com.travelshot.entity.ShootOrder;
import com.travelshot.entity.SysUser;
import com.travelshot.mapper.OriginalPhotoMapper;
import com.travelshot.mapper.PhotoPackageMapper;
import com.travelshot.mapper.PhotoSelectionMapper;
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
 * 选片：客户从原片里勾选精修张数。
 *
 * 业务规则：
 * 1) 超出套餐含精修张数的部分按张计费（默认 80 元/张）；
 * 2) 加选张数超过套餐张数的 50% 时需店长审核，审核通过才生成修片任务；
 * 3) 审核驳回后客户可重新提交，不计加选费。
 */
@Service
public class SelectionService {

    private final PhotoSelectionMapper selectionMapper;
    private final ShootOrderMapper orderMapper;
    private final PhotoPackageMapper packageMapper;
    private final OriginalPhotoMapper originalMapper;
    private final RetouchTaskMapper retouchMapper;
    private final SysUserMapper userMapper;

    @Value("${app.biz.extra-price:80}")
    private BigDecimal extraPrice;

    @Value("${app.biz.extra-approve-ratio:0.5}")
    private BigDecimal extraApproveRatio;

    public SelectionService(PhotoSelectionMapper selectionMapper, ShootOrderMapper orderMapper,
                            PhotoPackageMapper packageMapper, OriginalPhotoMapper originalMapper,
                            RetouchTaskMapper retouchMapper, SysUserMapper userMapper) {
        this.selectionMapper = selectionMapper;
        this.orderMapper = orderMapper;
        this.packageMapper = packageMapper;
        this.originalMapper = originalMapper;
        this.retouchMapper = retouchMapper;
        this.userMapper = userMapper;
    }

    /** 店长选片审核列表 */
    public PageResult<Map<String, Object>> page(long page, long size, Integer approveStatus, String keyword) {
        LambdaQueryWrapper<PhotoSelection> w = Wrappers.<PhotoSelection>lambdaQuery()
                .eq(approveStatus != null, PhotoSelection::getApproveStatus, approveStatus)
                .orderByDesc(PhotoSelection::getCreateTime);
        Page<PhotoSelection> p = selectionMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (PhotoSelection s : p.getRecords()) {
            Map<String, Object> m = view(s);
            if (keyword != null && !keyword.isBlank()) {
                String no = String.valueOf(m.get("orderNo"));
                if (!no.contains(keyword)) {
                    continue;
                }
            }
            rows.add(m);
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    public Map<String, Object> byOrder(Long orderId) {
        ShootOrder o = orderMapper.selectById(orderId);
        if (o == null) {
            throw new BizException(404, "订单不存在");
        }
        PhotoSelection s = selectionMapper.selectOne(Wrappers.<PhotoSelection>lambdaQuery()
                .eq(PhotoSelection::getOrderId, orderId).last("limit 1"));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("orderId", orderId);
        out.put("selection", s == null ? null : view(s));
        return out;
    }

    /**
     * 提交选片。
     * @param selectedIds 选中的原片 ID 列表
     */
    @Transactional
    public Map<String, Object> submit(Long orderId, List<Long> selectedIds) {
        ShootOrder o = orderMapper.selectById(orderId);
        if (o == null) {
            throw new BizException(404, "订单不存在");
        }
        if (!o.getCustomerId().equals(UserContext.userId()) && !"manager".equals(UserContext.roleCode())) {
            throw new BizException(403, "无权为他人订单选片");
        }
        if (o.getStatus() != null && (o.getStatus() >= 3 || o.getStatus() == 5)) {
            throw new BizException(400, "订单已进入修片或已取消，不能再修改选片");
        }
        if (selectedIds == null || selectedIds.isEmpty()) {
            throw new BizException(400, "请至少选择一张精修片");
        }
        if (o.getStatus() != null && o.getStatus() == 0) {
            throw new BizException(400, "摄影师尚未上传原片，无法选片");
        }
        // 校验选中的原片都属于本订单
        List<OriginalPhoto> all = originalMapper.selectList(Wrappers.<OriginalPhoto>lambdaQuery()
                .eq(OriginalPhoto::getOrderId, orderId));
        List<Long> validIds = new ArrayList<>();
        for (OriginalPhoto p : all) {
            validIds.add(p.getId());
        }
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (Long id : selectedIds) {
            if (!validIds.contains(id)) {
                throw new BizException(400, "所选原片不属于该订单");
            }
            if (sb.length() > 0) {
                sb.append(",");
            }
            sb.append(id);
            count++;
        }

        PhotoPackage pkg = packageMapper.selectById(o.getPackageId());
        int free = pkg == null || pkg.getRefinedCount() == null ? 0 : pkg.getRefinedCount();
        int extra = Math.max(0, count - free);
        BigDecimal fee = extraPrice.multiply(BigDecimal.valueOf(extra)).setScale(2, RoundingMode.HALF_UP);
        // 业务规则 2：加选超过套餐张数的 50% 需店长审核
        boolean needApprove = free > 0
                && BigDecimal.valueOf(extra).compareTo(extraApproveRatio.multiply(BigDecimal.valueOf(free))) > 0;

        PhotoSelection s = selectionMapper.selectOne(Wrappers.<PhotoSelection>lambdaQuery()
                .eq(PhotoSelection::getOrderId, orderId).last("limit 1"));
        boolean isNew = s == null;
        if (isNew) {
            s = new PhotoSelection();
            s.setOrderId(orderId);
        }
        s.setSelected(sb.toString());
        s.setSelectedCount(count);
        s.setExtraCount(extra);
        s.setExtraFee(fee);
        s.setNeedApprove(needApprove ? 1 : 0);
        s.setApproveStatus(needApprove ? 1 : 0);
        s.setRejectReason(null);
        s.setConfirmTime(LocalDateTime.now());
        if (isNew) {
            selectionMapper.insert(s);
        } else {
            selectionMapper.updateById(s);
        }

        // 回写原片勾选标记
        for (OriginalPhoto p : all) {
            int flag = s.getSelected().contains(String.valueOf(p.getId())) ? 1 : 0;
            if (p.getIsSelected() == null || p.getIsSelected() != flag) {
                p.setIsSelected(flag);
                originalMapper.updateById(p);
            }
        }

        if (needApprove) {
            // 待店长审核：停留在「选片中」，不生成修片任务
            o.setStatus(2);
            orderMapper.updateById(o);
        } else {
            o.setStatus(3);
            orderMapper.updateById(o);
            createTaskIfAbsent(o, count);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("selectedCount", count);
        out.put("extraCount", extra);
        out.put("extraFee", fee);
        out.put("needApprove", needApprove);
        out.put("approveStatus", s.getApproveStatus());
        return out;
    }

    /** 店长审核加选：通过则生成修片任务进入「修片中」，驳回则退回客户重选 */
    @Transactional
    public void audit(Long id, boolean pass, String reason) {
        PhotoSelection s = selectionMapper.selectById(id);
        if (s == null) {
            throw new BizException(404, "选片记录不存在");
        }
        if (s.getApproveStatus() == null || s.getApproveStatus() != 1) {
            throw new BizException(400, "该选片记录当前不需要审核");
        }
        ShootOrder o = orderMapper.selectById(s.getOrderId());
        if (o == null) {
            throw new BizException(404, "订单不存在");
        }
        s.setApproveBy(UserContext.userId());
        s.setApproveTime(LocalDateTime.now());
        if (pass) {
            s.setApproveStatus(2);
            selectionMapper.updateById(s);
            o.setStatus(3);
            orderMapper.updateById(o);
            createTaskIfAbsent(o, s.getSelectedCount());
        } else {
            s.setApproveStatus(3);
            s.setRejectReason(reason == null || reason.isBlank() ? "加选张数过多，请重新选择" : reason);
            selectionMapper.updateById(s);
            // 驳回：退回选片，删除已生成的空任务
            o.setStatus(1);
            orderMapper.updateById(o);
            RetouchTask t = retouchMapper.selectOne(Wrappers.<RetouchTask>lambdaQuery()
                    .eq(RetouchTask::getOrderId, o.getId()).last("limit 1"));
            if (t != null && t.getStatus() != null && t.getStatus() == 0) {
                retouchMapper.deleteById(t.getId());
            }
        }
    }

    private void createTaskIfAbsent(ShootOrder o, int photoCount) {
        Long exist = retouchMapper.selectCount(Wrappers.<RetouchTask>lambdaQuery()
                .eq(RetouchTask::getOrderId, o.getId()));
        if (exist != null && exist > 0) {
            RetouchTask t = retouchMapper.selectOne(Wrappers.<RetouchTask>lambdaQuery()
                    .eq(RetouchTask::getOrderId, o.getId()).last("limit 1"));
            t.setPhotoCount(photoCount);
            retouchMapper.updateById(t);
            return;
        }
        RetouchTask t = new RetouchTask();
        t.setOrderId(o.getId());
        t.setPhotoCount(photoCount);
        t.setStatus(0);
        t.setReworkCount(0);
        t.setReworkFee(BigDecimal.ZERO);
        retouchMapper.insert(t);
    }

    public Map<String, Object> view(PhotoSelection s) {
        ShootOrder o = orderMapper.selectById(s.getOrderId());
        PhotoPackage pkg = o == null ? null : packageMapper.selectById(o.getPackageId());
        SysUser cu = o == null ? null : userMapper.selectById(o.getCustomerId());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("orderId", s.getOrderId());
        m.put("orderNo", o == null ? "—" : o.getOrderNo());
        m.put("customerName", cu == null ? "—" : (cu.getRealName() == null ? cu.getUsername() : cu.getRealName()));
        m.put("packageName", pkg == null ? "—" : pkg.getName());
        m.put("refinedCount", pkg == null ? 0 : pkg.getRefinedCount());
        m.put("selectedCount", s.getSelectedCount());
        m.put("extraCount", s.getExtraCount());
        m.put("extraFee", s.getExtraFee());
        m.put("needApprove", s.getNeedApprove());
        m.put("approveStatus", s.getApproveStatus());
        m.put("rejectReason", s.getRejectReason());
        m.put("confirmTime", s.getConfirmTime());
        m.put("approveTime", s.getApproveTime());
        m.put("selected", s.getSelected());
        return m;
    }

    /** 解析前端的 id 数组（可能是 List<Integer>/List<String>） */
    public static List<Long> parseIds(Object raw) {
        List<Long> out = new ArrayList<>();
        if (raw instanceof List) {
            for (Object o : (List<?>) raw) {
                Long v = ParamUtil.longVal(o);
                if (v != null) {
                    out.add(v);
                }
            }
        }
        return out;
    }
}
