package com.travelshot.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travelshot.common.BizException;
import com.travelshot.common.PageResult;
import com.travelshot.common.ParamUtil;
import com.travelshot.entity.PhotoPackage;
import com.travelshot.mapper.PhotoPackageMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 套餐：店长维护价格与包含内容，客户在门户按城市、风格浏览。
 */
@Service
public class PackageService {

    private final PhotoPackageMapper packageMapper;

    public PackageService(PhotoPackageMapper packageMapper) {
        this.packageMapper = packageMapper;
    }

    public PageResult<Map<String, Object>> page(long page, long size, String keyword, String city,
                                                String style, Integer status) {
        LambdaQueryWrapper<PhotoPackage> w = Wrappers.<PhotoPackage>lambdaQuery()
                .like(keyword != null && !keyword.isBlank(), PhotoPackage::getName, keyword)
                .eq(city != null && !city.isBlank(), PhotoPackage::getCity, city)
                .eq(style != null && !style.isBlank(), PhotoPackage::getStyle, style)
                .eq(status != null, PhotoPackage::getStatus, status)
                .orderByDesc(PhotoPackage::getId);
        Page<PhotoPackage> p = packageMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (PhotoPackage x : p.getRecords()) {
            rows.add(view(x));
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 门户套餐列表：只给在售，风格/城市可筛 */
    public List<Map<String, Object>> onSale(String city, String style, String keyword) {
        List<PhotoPackage> list = packageMapper.selectList(Wrappers.<PhotoPackage>lambdaQuery()
                .eq(PhotoPackage::getStatus, 1)
                .eq(city != null && !city.isBlank(), PhotoPackage::getCity, city)
                .eq(style != null && !style.isBlank(), PhotoPackage::getStyle, style)
                .like(keyword != null && !keyword.isBlank(), PhotoPackage::getName, keyword)
                .orderByAsc(PhotoPackage::getPrice));
        List<Map<String, Object>> out = new ArrayList<>();
        for (PhotoPackage x : list) {
            out.add(view(x));
        }
        return out;
    }

    public Map<String, Object> detail(Long id) {
        PhotoPackage x = packageMapper.selectById(id);
        if (x == null) {
            throw new BizException(404, "套餐不存在");
        }
        return view(x);
    }

    public Map<String, Object> view(PhotoPackage x) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", x.getId());
        m.put("name", x.getName());
        m.put("city", x.getCity());
        m.put("days", x.getDays());
        m.put("price", x.getPrice());
        m.put("refinedCount", x.getRefinedCount());
        m.put("coverImage", x.getCoverImage());
        m.put("style", x.getStyle());
        m.put("intro", x.getIntro());
        m.put("status", x.getStatus());
        m.put("createTime", x.getCreateTime());
        return m;
    }

    @Transactional
    public Long save(Map<String, Object> body) {
        PhotoPackage x = new PhotoPackage();
        fill(x, body);
        packageMapper.insert(x);
        return x.getId();
    }

    @Transactional
    public void update(Long id, Map<String, Object> body) {
        PhotoPackage x = packageMapper.selectById(id);
        if (x == null) {
            throw new BizException(404, "套餐不存在");
        }
        fill(x, body);
        x.setId(id);
        packageMapper.updateById(x);
    }

    @Transactional
    public void toggle(Long id, Integer status) {
        PhotoPackage x = new PhotoPackage();
        x.setId(id);
        x.setStatus(status == null ? 0 : status);
        packageMapper.updateById(x);
    }

    private void fill(PhotoPackage x, Map<String, Object> body) {
        String name = ParamUtil.str(body.get("name"));
        if (name == null || name.isBlank()) {
            throw new BizException(400, "请填写套餐名称");
        }
        String city = ParamUtil.str(body.get("city"));
        if (city == null || city.isBlank()) {
            throw new BizException(400, "请选择拍摄城市");
        }
        String price = ParamUtil.str(body.get("price"));
        if (price == null || price.isBlank()) {
            throw new BizException(400, "请填写套餐价格");
        }
        try {
            x.setPrice(new BigDecimal(price));
        } catch (NumberFormatException e) {
            throw new BizException(400, "价格格式不正确");
        }
        x.setName(name);
        x.setCity(city);
        x.setDays(ParamUtil.intVal(body.get("days"), 1));
        x.setRefinedCount(ParamUtil.intVal(body.get("refinedCount"), 10));
        x.setCoverImage(ParamUtil.str(body.get("coverImage")));
        x.setStyle(ParamUtil.str(body.get("style")));
        x.setIntro(ParamUtil.str(body.get("intro")));
        x.setStatus(ParamUtil.intVal(body.get("status"), 1));
    }

    /** 城市与风格枚举，供前端筛选下拉 */
    public Map<String, Object> options() {
        List<PhotoPackage> all = packageMapper.selectList(Wrappers.<PhotoPackage>lambdaQuery()
                .select(PhotoPackage::getCity, PhotoPackage::getStyle).eq(PhotoPackage::getStatus, 1));
        List<String> cities = new ArrayList<>();
        List<String> styles = new ArrayList<>();
        for (PhotoPackage x : all) {
            if (x.getCity() != null && !cities.contains(x.getCity())) {
                cities.add(x.getCity());
            }
            if (x.getStyle() != null && !styles.contains(x.getStyle())) {
                styles.add(x.getStyle());
            }
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("cities", cities);
        m.put("styles", styles);
        return m;
    }
}
