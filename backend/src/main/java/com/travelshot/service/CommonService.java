package com.travelshot.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.travelshot.common.UserContext;
import com.travelshot.entity.SysNotice;
import com.travelshot.mapper.SysNoticeMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 公共字典与公告：字典用于前端下拉与标签文案，公告供门户首页与后台管理共用。
 */
@Service
public class CommonService {

    private final SysNoticeMapper noticeMapper;

    public CommonService(SysNoticeMapper noticeMapper) {
        this.noticeMapper = noticeMapper;
    }

    /** 字典项：type 见下面 switch，返回 [{label, value}] */
    public List<Map<String, Object>> dict(String type) {
        List<Map<String, Object>> out = new ArrayList<>();
        String[] labels;
        switch (type == null ? "" : type) {
            case "orderStatus":
                labels = new String[]{"待拍摄", "已拍摄", "选片中", "修片中", "已交付", "已取消"};
                break;
            case "taskStatus":
                labels = new String[]{"待领取", "修图中", "待确认", "已确认", "返工中"};
                break;
            case "slotStatus":
                labels = new String[]{"可约", "已定", "停用"};
                break;
            case "approveStatus":
                labels = new String[]{"无需审核", "待店长审核", "已通过", "已驳回"};
                break;
            case "payStatus":
                labels = new String[]{"未支付", "已付定金", "已付全款"};
                break;
            case "roleCode":
                labels = new String[]{"店长", "摄影师", "修图师", "客户"};
                String[] codes = {"manager", "photographer", "retoucher", "customer"};
                for (int i = 0; i < labels.length; i++) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("label", labels[i]);
                    m.put("value", codes[i]);
                    out.add(m);
                }
                return out;
            case "noticeStatus":
                labels = new String[]{"草稿", "已发布", "已下线"};
                break;
            default:
                labels = new String[0];
        }
        for (int i = 0; i < labels.length; i++) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("label", labels[i]);
            m.put("value", i);
            out.add(m);
        }
        return out;
    }

    /** 门户公告：已发布，且目标角色为空或 customer */
    public List<Map<String, Object>> noticeForCustomer() {
        List<SysNotice> list = noticeMapper.selectList(Wrappers.<SysNotice>lambdaQuery()
                .eq(SysNotice::getPublishStatus, 1)
                .and(w -> w.isNull(SysNotice::getTargetRole).or().eq(SysNotice::getTargetRole, "customer"))
                .orderByDesc(SysNotice::getPublishAt));
        List<Map<String, Object>> out = new ArrayList<>();
        for (SysNotice n : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", n.getId());
            m.put("title", n.getTitle());
            m.put("content", n.getContent());
            m.put("publishAt", n.getPublishAt());
            out.add(m);
        }
        return out;
    }

    /** 当前登录人可见的公告（按角色过滤，后台顶栏用） */
    public List<Map<String, Object>> noticeForMe() {
        String role = UserContext.roleCode();
        List<SysNotice> list = noticeMapper.selectList(Wrappers.<SysNotice>lambdaQuery()
                .eq(SysNotice::getPublishStatus, 1)
                .and(w -> w.isNull(SysNotice::getTargetRole).or().eq(SysNotice::getTargetRole, role))
                .orderByDesc(SysNotice::getPublishAt).last("limit 5"));
        List<Map<String, Object>> out = new ArrayList<>();
        for (SysNotice n : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", n.getId());
            m.put("title", n.getTitle());
            m.put("content", n.getContent());
            m.put("publishAt", n.getPublishAt());
            out.add(m);
        }
        return out;
    }
}
