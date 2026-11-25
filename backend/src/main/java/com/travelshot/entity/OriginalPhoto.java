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
 * 原片库，摄影师上传的原始照片，客户从中勾选精修。
 */
@Data
@TableName("original_photo")
public class OriginalPhoto {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 订单 */
    private Long orderId;

    /** 原片地址（带水印预览用同一张） */
    private String filePath;

    /** 0 未选 1 已选为精修 */
    private Integer isSelected;

    /** 上传时间 */
    private LocalDateTime uploadTime;

    @TableField(fill = FieldFill.INSERT)
    /** 创建时间 */
    private LocalDateTime createTime;
}
