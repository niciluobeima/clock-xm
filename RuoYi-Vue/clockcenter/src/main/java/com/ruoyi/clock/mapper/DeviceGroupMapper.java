package com.ruoyi.clock.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.ruoyi.clock.domain.DeviceGroup;

/**
 * 设备分组 Mapper。
 *
 * @author clockcenter
 */
public interface DeviceGroupMapper
{
    /** 分组列表（附带组内设备数、在线数统计）。 */
    List<DeviceGroup> selectList();

    DeviceGroup selectByGroupId(String groupId);

    int existsByName(@Param("groupName") String groupName, @Param("excludeGroupId") String excludeGroupId);

    int insert(DeviceGroup group);

    int update(DeviceGroup group);

    int deleteByGroupId(String groupId);
}
