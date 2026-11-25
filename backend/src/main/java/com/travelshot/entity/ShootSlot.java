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
 * 拍摄档期，按天占用；定金支付后 status 置 1 并写入 order_id。
 */
@Data
@TableName("shoot_slot")
public class ShootSlot {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 摄影师 */
    private Long photographerId;

    /** 日期 */
    private LocalDate shootDate;

    /** 0 可约 1 已定 2 停用 */
    private Integer status;

    /** 占用订单 */
    private Long orderId;

    @TableField(fill = FieldFill.INSERT)
    /** 创建时间 */
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    /** 更新时间 */
    private LocalDateTime updateTime;
}
