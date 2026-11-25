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
import com.travelshot.entity.Photographer;
import com.travelshot.entity.RetouchTask;
import com.travelshot.entity.ShootOrder;
import com.travelshot.entity.ShootSlot;
import com.travelshot.entity.SysUser;
import com.travelshot.mapper.OriginalPhotoMapper;
import com.travelshot.mapper.PhotoPackageMapper;
import com.travelshot.mapper.PhotoSelectionMapper;
import com.travelshot.mapper.PhotographerMapper;
import com.travelshot.mapper.RetouchTaskMapper;
import com.travelshot.mapper.ShootOrderMapper;
import com.travelshot.mapper.ShootSlotMapper;
import com.travelshot.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 订单：下单锁档期、摄影师上传原片、客户查看进度、取消与改期。
 *
 * 状态机（与需求文档 4.4 一致）：
 * 0 待拍摄 → 1 已拍摄（原片已上传）→ 2 选片中（客户已提交选片）
 * → 3 修片中（已派单/已领取）→ 4 已交付（客户确认成片）；任意阶段可 5 已取消。
 */
@Service
public class OrderService {

    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final ShootOrderMapper orderMapper;
    private final ShootSlotMapper slotMapper;
    private final PhotoPackageMapper packageMapper;
    private final PhotographerMapper photographerMapper;
    private final SysUserMapper userMapper;
    private final OriginalPhotoMapper originalMapper;
    private final PhotoSelectionMapper selectionMapper;
    private final RetouchTaskMapper retouchMapper;

    @Value("${app.biz.deposit-ratio:0.3}")
    private double depositRatio;

    public OrderService(ShootOrderMapper orderMapper, ShootSlotMapper slotMapper,
                        PhotoPackageMapper packageMapper, PhotographerMapper photographerMapper,
                        SysUserMapper userMapper, OriginalPhotoMapper originalMapper,
                        PhotoSelectionMapper selectionMapper, RetouchTaskMapper retouchMapper) {
        this.orderMapper = orderMapper;
        this.slotMapper = slotMapper;
        this.packageMapper = packageMapper;
        this.photographerMapper = photographerMapper;
        this.userMapper = userMapper;
        this.originalMapper = originalMapper;
        this.selectionMapper = selectionMapper;
        this.retouchMapper = retouchMapper;
    }

    /** 后台订单列表：店长看全部，摄影师只看自己的单 */
    public PageResult<Map<String, Object>> page(long page, long size, String keyword, Integer status,
                                                Long photographerId) {
        LambdaQueryWrapper<ShootOrder> w = Wrappers.<ShootOrder>lambdaQuery()
                .eq(status != null, ShootOrder::getStatus, status)
                .like(keyword != null && !keyword.isBlank(), ShootOrder::getOrderNo, keyword)
                .eq(photographerId != null, ShootOrder::getPhotographerId, photographerId)
                .orderByDesc(ShootOrder::getCreateTime);
        if ("photographer".equals(UserContext.roleCode())) {
            Photographer me = photographerMapper.selectOne(Wrappers.<Photographer>lambdaQuery()
                    .eq(Photographer::getUserId, UserContext.userId()).last("limit 1"));
            if (me == null) {
                return PageResult.of(new ArrayList<>(), 0, page, size);
            }
            w.eq(ShootOrder::getPhotographerId, me.getId());
        }
        Page<ShootOrder> p = orderMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (ShootOrder o : p.getRecords()) {
            rows.add(view(o, false));
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 我的订单（客户） */
    public PageResult<Map<String, Object>> mine(long page, long size, Integer status) {
        Page<ShootOrder> p = orderMapper.selectPage(new Page<>(page, size),
                Wrappers.<ShootOrder>lambdaQuery()
                        .eq(ShootOrder::getCustomerId, UserContext.userId())
                        .eq(status != null, ShootOrder::getStatus, status)
                        .orderByDesc(ShootOrder::getCreateTime));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (ShootOrder o : p.getRecords()) {
            rows.add(view(o, false));
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /**
     * 创建订单并锁定档期。
     * 关键校验：套餐在售、摄影师在职、当天档期存在且状态为「可约」。
     * 定金按订单金额的 30% 计算，支付后立即把档期置为已定，写回 order_id。
     */
    @Transactional
    public Map<String, Object> create(Map<String, Object> body) {
        Long packageId = ParamUtil.longVal(body.get("packageId"));
        Long photographerId = ParamUtil.longVal(body.get("photographerId"));
        LocalDate shootDate = ParamUtil.date(body.get("shootDate"));
        if (packageId == null || photographerId == null || shootDate == null) {
            throw new BizException(400, "请选择套餐、摄影师与拍摄日期");
        }
        PhotoPackage pkg = packageMapper.selectById(packageId);
        if (pkg == null || pkg.getStatus() == null || pkg.getStatus() != 1) {
            throw new BizException(400, "套餐不存在或已下架");
        }
        Photographer pg = photographerMapper.selectById(photographerId);
        if (pg == null || pg.getStatus() == null || pg.getStatus() != 1) {
            throw new BizException(400, "摄影师不存在或已休假");
        }
        ShootSlot slot = slotMapper.selectOne(Wrappers.<ShootSlot>lambdaQuery()
                .eq(ShootSlot::getPhotographerId, photographerId)
                .eq(ShootSlot::getShootDate, shootDate).last("limit 1"));
        if (slot == null) {
            throw new BizException(400, "该摄影师当日未开放档期，请另选日期");
        }
        if (slot.getStatus() != null && slot.getStatus() != 0) {
            throw new BizException(400, "该档期已被预定或停用，请另选日期");
        }

        BigDecimal amount = pkg.getPrice();
        BigDecimal deposit = amount.multiply(BigDecimal.valueOf(depositRatio))
                .setScale(2, RoundingMode.HALF_UP);

        ShootOrder o = new ShootOrder();
        o.setOrderNo("SO" + LocalDateTime.now().format(NO_FMT)
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000)));
        o.setCustomerId(UserContext.userId());
        o.setPackageId(packageId);
        o.setPhotographerId(photographerId);
        o.setShootDate(shootDate);
        o.setAmount(amount);
        o.setDeposit(deposit);
        o.setBalance(amount.subtract(deposit));
        o.setPayStatus(1);
        o.setStatus(0);
        SysUser me = userMapper.selectById(UserContext.userId());
        String contact = ParamUtil.str(body.get("contactName"));
        o.setContactName(contact == null || contact.isBlank()
                ? (me == null ? "客户" : me.getRealName()) : contact);
        o.setContactPhone(ParamUtil.str(body.get("contactPhone")));
        o.setCity(pkg.getCity());
        o.setRemark(ParamUtil.str(body.get("remark")));
        orderMapper.insert(o);

        // 定金支付 → 档期锁定（business rule 1）
        slot.setStatus(1);
        slot.setOrderId(o.getId());
        slotMapper.updateById(slot);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("orderId", o.getId());
        out.put("orderNo", o.getOrderNo());
        out.put("amount", o.getAmount());
        out.put("deposit", o.getDeposit());
        return out;
    }

    /** 摄影师上传原片：写入原片库，订单进入「已拍摄」，客户即可在线选片 */
    @Transactional
    public Map<String, Object> uploadOriginals(Long orderId, List<String> photos) {
        ShootOrder o = orderMapper.selectById(orderId);
        if (o == null) {
            throw new BizException(404, "订单不存在");
        }
        assertPhotographerOf(o);
        if (o.getStatus() != null && (o.getStatus() == 4 || o.getStatus() == 5)) {
            throw new BizException(400, "订单已交付或已取消，不能再上传原片");
        }
        if (photos == null || photos.isEmpty()) {
            throw new BizException(400, "请选择要上传的原片");
        }
        int added = 0;
        for (String url : photos) {
            if (url == null || url.isBlank()) {
                continue;
            }
            OriginalPhoto p = new OriginalPhoto();
            p.setOrderId(orderId);
            p.setFilePath(url.trim());
            p.setIsSelected(0);
            p.setUploadTime(LocalDateTime.now());
            originalMapper.insert(p);
            added++;
        }
        if (o.getStatus() == null || o.getStatus() == 0) {
            o.setStatus(1);
            orderMapper.updateById(o);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("added", added);
        out.put("total", originalMapper.selectCount(Wrappers.<OriginalPhoto>lambdaQuery()
                .eq(OriginalPhoto::getOrderId, orderId)));
        return out;
    }

    /** 原片列表：客户看自己的单，摄影师看自己拍的单 */
    public List<Map<String, Object>> originals(Long orderId) {
        ShootOrder o = orderMapper.selectById(orderId);
        if (o == null) {
            throw new BizException(404, "订单不存在");
        }
        assertVisible(o);
        List<OriginalPhoto> list = originalMapper.selectList(Wrappers.<OriginalPhoto>lambdaQuery()
                .eq(OriginalPhoto::getOrderId, orderId).orderByAsc(OriginalPhoto::getId));
        List<Map<String, Object>> out = new ArrayList<>();
        for (OriginalPhoto p : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.getId());
            m.put("filePath", p.getFilePath());
            m.put("isSelected", p.getIsSelected());
            m.put("uploadTime", p.getUploadTime());
            out.add(m);
        }
        return out;
    }

    @Transactional
    public void cancel(Long id, String reason) {
        ShootOrder o = orderMapper.selectById(id);
        if (o == null) {
            throw new BizException(404, "订单不存在");
        }
        if (!"manager".equals(UserContext.roleCode()) && !o.getCustomerId().equals(UserContext.userId())) {
            throw new BizException(403, "无权取消他人订单");
        }
        if (o.getStatus() != null && o.getStatus() >= 3) {
            throw new BizException(400, "订单已进入修片环节，请联系店长线下处理");
        }
        o.setStatus(5);
        o.setCancelReason(reason == null || reason.isBlank() ? "客户取消" : reason);
        orderMapper.updateById(o);
        // 释放档期
        ShootSlot slot = slotMapper.selectOne(Wrappers.<ShootSlot>lambdaQuery()
                .eq(ShootSlot::getPhotographerId, o.getPhotographerId())
                .eq(ShootSlot::getShootDate, o.getShootDate()).last("limit 1"));
        if (slot != null && id.equals(slot.getOrderId())) {
            slot.setStatus(0);
            slot.setOrderId(null);
            slotMapper.updateById(slot);
        }
    }

    public Map<String, Object> detail(Long id) {
        ShootOrder o = orderMapper.selectById(id);
        if (o == null) {
            throw new BizException(404, "订单不存在");
        }
        assertVisible(o);
        return view(o, true);
    }

    /** 进度时间轴：客户在门户、店长在订单详情共用 */
    public Map<String, Object> progress(Long id) {
        ShootOrder o = orderMapper.selectById(id);
        if (o == null) {
            throw new BizException(404, "订单不存在");
        }
        assertVisible(o);
        List<Map<String, Object>> steps = new ArrayList<>();
        step(steps, "提交订单", o.getCreateTime(), "定金 ¥" + o.getDeposit() + " 已支付，档期锁定",
                o.getStatus() != null && o.getStatus() >= 0);
        step(steps, "完成拍摄", originalsUploadTime(id), "摄影师 " + photographerName(o.getPhotographerId())
                + "，原片 " + originalMapper.selectCount(Wrappers.<OriginalPhoto>lambdaQuery()
                .eq(OriginalPhoto::getOrderId, id)) + " 张", o.getStatus() != null && o.getStatus() >= 1);

        PhotoSelection sel = selectionMapper.selectOne(Wrappers.<PhotoSelection>lambdaQuery()
                .eq(PhotoSelection::getOrderId, id).last("limit 1"));
        step(steps, "提交选片", sel == null ? null : sel.getConfirmTime(),
                sel == null ? "客户尚未提交选片" :
                        "选中 " + sel.getSelectedCount() + " 张，加选 " + sel.getExtraCount() + " 张",
                sel != null);

        RetouchTask task = retouchMapper.selectOne(Wrappers.<RetouchTask>lambdaQuery()
                .eq(RetouchTask::getOrderId, id).last("limit 1"));
        String rtDesc = "等待修图师领取任务";
        if (task != null) {
            rtDesc = "修图师 " + (task.getRetoucherId() == null ? "待派单" : retoucherName(task.getRetoucherId()))
                    + " · 精修 " + task.getPhotoCount() + " 张 · 返工 " + task.getReworkCount() + " 次";
        }
        step(steps, "修片制作", task == null ? null : task.getClaimTime(), rtDesc,
                task != null && task.getStatus() != null && task.getStatus() >= 1);
        step(steps, "待客户确认", task == null ? null : task.getSubmitTime(), "成片先给带水印预览",
                task != null && task.getStatus() != null && task.getStatus() >= 2);
        step(steps, "已交付", o.getDeliverTime(), "高清无水印成片开放下载",
                o.getStatus() != null && o.getStatus() == 4);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("orderId", id);
        out.put("orderNo", o.getOrderNo());
        out.put("status", o.getStatus());
        out.put("steps", steps);
        return out;
    }

    private void step(List<Map<String, Object>> list, String name, LocalDateTime time, String desc, boolean done) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", name);
        m.put("time", time);
        m.put("desc", desc);
        m.put("done", done);
        list.add(m);
    }

    private LocalDateTime originalsUploadTime(Long orderId) {
        OriginalPhoto first = originalMapper.selectOne(Wrappers.<OriginalPhoto>lambdaQuery()
                .eq(OriginalPhoto::getOrderId, orderId)
                .orderByAsc(OriginalPhoto::getId).last("limit 1"));
        return first == null ? null : first.getUploadTime();
    }

    public Map<String, Object> view(ShootOrder o, boolean withExtra) {
        PhotoPackage pkg = packageMapper.selectById(o.getPackageId());
        Photographer pg = photographerMapper.selectById(o.getPhotographerId());
        SysUser cu = userMapper.selectById(o.getCustomerId());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", o.getId());
        m.put("orderNo", o.getOrderNo());
        m.put("customerId", o.getCustomerId());
        m.put("customerName", cu == null ? "—" : (cu.getRealName() == null ? cu.getUsername() : cu.getRealName()));
        m.put("customerPhone", o.getContactPhone() != null ? o.getContactPhone()
                : (cu == null ? "" : cu.getPhone()));
        m.put("packageId", o.getPackageId());
        m.put("packageName", pkg == null ? "—" : pkg.getName());
        m.put("packageCover", pkg == null ? null : pkg.getCoverImage());
        m.put("refinedCount", pkg == null ? 0 : pkg.getRefinedCount());
        m.put("photographerId", o.getPhotographerId());
        m.put("photographerName", pg == null ? "—" : pg.getName());
        m.put("photographerAvatar", pg == null ? null : pg.getAvatar());
        m.put("shootDate", o.getShootDate());
        m.put("city", o.getCity());
        m.put("amount", o.getAmount());
        m.put("deposit", o.getDeposit());
        m.put("balance", o.getBalance());
        m.put("payStatus", o.getPayStatus());
        m.put("status", o.getStatus());
        m.put("contactName", o.getContactName());
        m.put("remark", o.getRemark());
        m.put("deliverTime", o.getDeliverTime());
        m.put("cancelReason", o.getCancelReason());
        m.put("createTime", o.getCreateTime());
        if (withExtra) {
            PhotoSelection sel = selectionMapper.selectOne(Wrappers.<PhotoSelection>lambdaQuery()
                    .eq(PhotoSelection::getOrderId, o.getId()).last("limit 1"));
            RetouchTask task = retouchMapper.selectOne(Wrappers.<RetouchTask>lambdaQuery()
                    .eq(RetouchTask::getOrderId, o.getId()).last("limit 1"));
            m.put("selection", sel);
            m.put("retouch", task == null ? null : taskView(task));
            m.put("originalCount", originalMapper.selectCount(Wrappers.<OriginalPhoto>lambdaQuery()
                    .eq(OriginalPhoto::getOrderId, o.getId())));
        }
        return m;
    }

    /** 修片任务视图：未确认前只下发带水印的 previewPhotos，确认后才给 finalPhotos */
    public Map<String, Object> taskView(RetouchTask t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("orderId", t.getOrderId());
        m.put("retoucherId", t.getRetoucherId());
        m.put("retoucherName", t.getRetoucherId() == null ? null : retoucherName(t.getRetoucherId()));
        m.put("photoCount", t.getPhotoCount());
        m.put("status", t.getStatus());
        m.put("reworkCount", t.getReworkCount());
        m.put("reworkFee", t.getReworkFee());
        m.put("reworkReason", t.getReworkReason());
        m.put("claimTime", t.getClaimTime());
        m.put("submitTime", t.getSubmitTime());
        m.put("deliverTime", t.getDeliverTime());
        m.put("photos", split(t.getPhotos()));
        // 业务规则 4：未确认成片前只提供带水印预览图
        boolean confirmed = t.getStatus() != null && t.getStatus() == 3;
        m.put("finalPhotos", confirmed ? split(t.getFinalPhotos()) : new ArrayList<>());
        m.put("canDownload", confirmed);
        return m;
    }

    private List<String> split(String s) {
        List<String> out = new ArrayList<>();
        if (s != null && !s.isBlank()) {
            for (String x : s.split(",")) {
                if (!x.isBlank()) {
                    out.add(x.trim());
                }
            }
        }
        return out;
    }

    private String photographerName(Long id) {
        Photographer p = photographerMapper.selectById(id);
        return p == null ? "—" : p.getName();
    }

    private String retoucherName(Long id) {
        SysUser u = userMapper.selectById(id);
        return u == null ? "—" : (u.getRealName() == null ? u.getUsername() : u.getRealName());
    }

    private void assertPhotographerOf(ShootOrder o) {
        if ("manager".equals(UserContext.roleCode())) {
            return;
        }
        Photographer me = photographerMapper.selectOne(Wrappers.<Photographer>lambdaQuery()
                .eq(Photographer::getUserId, UserContext.userId()).last("limit 1"));
        if (me == null || !me.getId().equals(o.getPhotographerId())) {
            throw new BizException(403, "只能操作分配给自己的订单");
        }
    }

    private void assertVisible(ShootOrder o) {
        String role = UserContext.roleCode();
        if ("manager".equals(role)) {
            return;
        }
        if ("customer".equals(role)) {
            if (!o.getCustomerId().equals(UserContext.userId())) {
                throw new BizException(403, "无权查看他人订单");
            }
            return;
        }
        if ("photographer".equals(role)) {
            assertPhotographerOf(o);
            return;
        }
        if (!"retoucher".equals(role)) {
            throw new BizException(403, "无权查看该订单");
        }
        // 修图师只能看自己名下的任务
        RetouchTask t = retouchMapper.selectOne(Wrappers.<RetouchTask>lambdaQuery()
                .eq(RetouchTask::getOrderId, o.getId()).last("limit 1"));
        if (t == null || t.getRetoucherId() == null || !t.getRetoucherId().equals(UserContext.userId())) {
            throw new BizException(403, "只能查看自己名下的修片任务");
        }
    }
}
