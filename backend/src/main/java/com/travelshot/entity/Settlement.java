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
 * 月度结算，修图师按张计件、摄影师按单分成，返工扣款自动计入。
 */
@Data
@TableName("settlement")
public class Settlement {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 结算月份 yyyy-MM */
    private String settleMonth;

    /** 结算对象（摄影师/修图师 ID） */
    private Long targetId;

    /** photographer / retoucher */
    private String targetType;

    /** 结算对象姓名 */
    private String targetName;

    /** 完成单数 */
    private Integer orderCount;

    /** 精修张数 */
    private Integer photoCount;

    /** 返工扣款 */
    private BigDecimal reworkDeduct;

    /** 结算金额 */
    private BigDecimal amount;

    /** 0 待结算 1 已结算 */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    /** 创建时间 */
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    /** 更新时间 */
    private LocalDateTime updateTime;
}
