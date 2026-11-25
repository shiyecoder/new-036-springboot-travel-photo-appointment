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
 * 选片记录，selected 存选中的原片 ID 列表。
 */
@Data
@TableName("photo_selection")
public class PhotoSelection {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 订单 */
    private Long orderId;

    /** 选中原片 ID 列表（逗号分隔） */
    private String selected;

    /** 选中张数 */
    private Integer selectedCount;

    /** 加选张数 */
    private Integer extraCount;

    /** 加选费用 */
    private BigDecimal extraFee;

    /** 0 无需审核 1 需店长审核 */
    private Integer needApprove;

    /** 0 无需 1 待审核 2 已通过 3 已驳回 */
    private Integer approveStatus;

    /** 审核人 */
    private Long approveBy;

    /** 审核时间 */
    private LocalDateTime approveTime;

    /** 驳回原因 */
    private String rejectReason;

    /** 确认时间 */
    private LocalDateTime confirmTime;

    @TableField(fill = FieldFill.INSERT)
    /** 创建时间 */
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    /** 更新时间 */
    private LocalDateTime updateTime;
}
