package com.travelshot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.travelshot.entity.SysOperationLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 操作日志数据访问层，单表 CRUD 由 MyBatis-Plus 提供，复杂查询在 Service 内组装。
 */
@Mapper
public interface SysOperationLogMapper extends BaseMapper<SysOperationLog> {
}
