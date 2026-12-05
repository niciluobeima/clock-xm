package com.ruoyi.clock.mapper;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.ruoyi.clock.domain.Sensor;

/**
 * 温湿度采集盒 Mapper。
 *
 * @author clockcenter
 */
public interface SensorMapper
{
    List<Sensor> selectList(@Param("sensorName") String sensorName);

    Sensor selectBySensorId(String sensorId);

    int insert(Sensor sensor);

    int update(Sensor sensor);

    /** 更新采集盒最新值（上报时调用）。 */
    int updateReading(@Param("sensorId") String sensorId, @Param("temp") BigDecimal temp,
            @Param("humidity") BigDecimal humidity, @Param("now") Date now);

    /** 插入一条历史数据（上报时调用）。 */
    int insertReading(@Param("sensorId") String sensorId, @Param("temp") BigDecimal temp,
            @Param("humidity") BigDecimal humidity, @Param("now") Date now);

    /** 删除指定时间之前的历史数据（自动清理用）。 */
    int deleteReadingOlderThan(Date time);

    int deleteByIds(String[] sensorIds);
}
