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
 * 统一上传记录，业务表只存 URL，便于清理与防盗链。
 */
@Data
@TableName("sys_file")
public class SysFile {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 业务类型 */
    private String bizType;

    /** 原始文件名 */
    private String originName;

    /** 存储路径 */
    private String storagePath;

    /** 字节数 */
    private Long fileSize;

    /** MIME 类型 */
    private String mimeType;

    /** 上传人 */
    private Long uploaderId;

    @TableField(fill = FieldFill.INSERT)
    /** 上传时间 */
    private LocalDateTime createTime;
}
