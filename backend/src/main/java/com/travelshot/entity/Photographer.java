package com.travelshot.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 摄影师，档期与作品；一个摄影师对应一个登录账号。
 */
@Data
@TableName("photographer")
public class Photographer {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 关联登录账号 */
    private Long userId;

    /** 姓名 */
    private String name;

    /** 常驻城市 */
    private String city;

    /** 擅长风格 */
    private String style;

    /** 作品图（逗号分隔多张） */
    private String works;

    /** 头像 */
    private String avatar;

    /** 简介 */
    private String intro;

    /** 评分 */
    private BigDecimal rating;

    /** 1 在职 0 休假 */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    /** 创建时间 */
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    /** 更新时间 */
    private LocalDateTime updateTime;

    @TableLogic
    /** 逻辑删除 */
    private Integer deleted;
}
