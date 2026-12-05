package com.ruoyi.clock.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.ruoyi.clock.domain.PowerSchedule;

/**
 * 设备定时开关机 Mapper。
 *
 * @author clockcenter
 */
public interface PowerScheduleMapper
{
    List<PowerSchedule> selectByDeviceId(@Param("deviceId") String deviceId);

    List<PowerSchedule> selectByDayOfWeek(@Param("dayOfWeek") int dayOfWeek);

    int insert(PowerSchedule schedule);

    int update(PowerSchedule schedule);

    int deleteByDeviceId(@Param("deviceId") String deviceId);
}
