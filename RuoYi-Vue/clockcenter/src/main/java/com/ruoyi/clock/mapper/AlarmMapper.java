package com.ruoyi.clock.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.ruoyi.clock.domain.Alarm;

/**
 * 告警 Mapper。
 *
 * @author clockcenter
 */
public interface AlarmMapper
{
    Alarm selectByAlarmId(String alarmId);

    List<Alarm> selectList(@Param("deviceId") String deviceId, @Param("status") Integer status, @Param("limit") int limit);

    int insert(Alarm alarm);

    int updateStatus(@Param("alarmId") String alarmId, @Param("status") Integer status);

    int deleteByAlarmId(String alarmId);

    int deleteAll();

    int count();

    int countUnhandled();
}
