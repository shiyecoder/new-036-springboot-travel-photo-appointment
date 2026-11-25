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
 * 拍摄订单，全流程主单。
 */
@Data
@TableName("shoot_order")
public class ShootOrder {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 订单号 */
    private String orderNo;

    /** 客户 */
    private Long customerId;

    /** 套餐 */
    private Long packageId;

    /** 摄影师 */
    private Long photographerId;

    /** 拍摄日期 */
    private LocalDate shootDate;

    /** 订单金额 */
    private BigDecimal amount;

    /** 已付定金 */
    private BigDecimal deposit;

    /** 待付尾款 */
    private BigDecimal balance;

    /** 0 未付 1 已付定金 2 已付全款 */
    private Integer payStatus;

    /** 0 待拍摄 1 已拍摄 2 选片中 3 修片中 4 已交付 5 已取消 */
    private Integer status;

    /** 联系人 */
    private String contactName;

    /** 联系电话 */
    private String contactPhone;

    /** 拍摄城市 */
    private String city;

    /** 备注 */
    private String remark;

    /** 交付时间 */
    private LocalDateTime deliverTime;

    /** 取消原因 */
    private String cancelReason;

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
