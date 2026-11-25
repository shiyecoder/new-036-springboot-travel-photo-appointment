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
 * 修片任务，分配给修图师，含返工次数与超次费用。
 */
@Data
@TableName("retouch_task")
public class RetouchTask {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 订单 */
    private Long orderId;

    /** 修图师 */
    private Long retoucherId;

    /** 成片（带水印预览，逗号分隔） */
    private String photos;

    /** 高清无水印成片（确认后才下发） */
    private String finalPhotos;

    /** 精修张数 */
    private Integer photoCount;

    /** 0 待领取 1 修图中 2 待确认 3 已确认 4 返工中 */
    private Integer status;

    /** 返工次数 */
    private Integer reworkCount;

    /** 超次返工费 */
    private BigDecimal reworkFee;

    /** 返工原因 */
    private String reworkReason;

    /** 领取时间 */
    private LocalDateTime claimTime;

    /** 提交时间 */
    private LocalDateTime submitTime;

    /** 交付时间 */
    private LocalDateTime deliverTime;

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
