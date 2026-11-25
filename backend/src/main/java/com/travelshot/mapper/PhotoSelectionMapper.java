package com.travelshot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.travelshot.entity.PhotoSelection;
import org.apache.ibatis.annotations.Mapper;

/**
 * 选片记录数据访问层，单表 CRUD 由 MyBatis-Plus 提供，复杂查询在 Service 内组装。
 */
@Mapper
public interface PhotoSelectionMapper extends BaseMapper<PhotoSelection> {
}
