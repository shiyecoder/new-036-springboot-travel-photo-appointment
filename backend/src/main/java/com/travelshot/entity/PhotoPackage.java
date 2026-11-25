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
 * 旅拍套餐，价格与包含内容；refined_count 决定客户可免费选的张数。
 */
@Data
@TableName("photo_package")
public class PhotoPackage {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 套餐名 */
    private String name;

    /** 拍摄城市 */
    private String city;

    /** 拍摄天数 */
    private Integer days;

    /** 价格 */
    private BigDecimal price;

    /** 含精修张数 */
    private Integer refinedCount;

    /** 封面图 */
    private String coverImage;

    /** 风格标签 */
    private String style;

    /** 套餐说明 */
    private String intro;

    /** 1 在售 0 下架 */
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
