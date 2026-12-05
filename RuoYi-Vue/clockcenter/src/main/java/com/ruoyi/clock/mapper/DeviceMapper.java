package com.ruoyi.clock.mapper;

import java.util.Date;
import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.ruoyi.clock.domain.Device;

/**
 * 设备 Mapper。
 *
 * @author clockcenter
 */
public interface DeviceMapper
{
    Device selectByDeviceId(String deviceId);

    List<Device> selectList(@Param("type") String type, @Param("region") String region, @Param("online") Boolean online);

    List<Device> selectByGroupId(@Param("groupId") String groupId);

    List<String> selectIdsByPrefix(@Param("prefix") String prefix);

    List<Device> selectByStatus(@Param("status") Integer status);

    List<Device> selectByStatusAndPrevNotNull(@Param("status") Integer status);

    List<Device> selectOnlineExpired(@Param("cutoff") Date cutoff);

    int insert(Device device);

    int update(Device device);

    int updateHeartbeat(@Param("deviceId") String deviceId, @Param("now") Date now,
            @Param("displayMode") String displayMode, @Param("displayContent") String displayContent);

    int updateSecret(@Param("deviceId") String deviceId, @Param("deviceSecret") String deviceSecret, @Param("plainSecret") String plainSecret, @Param("now") Date now);

    int updateOnline(@Param("deviceId") String deviceId, @Param("online") Boolean online, @Param("now") Date now);

    int updateCurrentTemplate(@Param("deviceId") String deviceId, @Param("templateId") String templateId, @Param("now") Date now);

    int updateBrightness(@Param("deviceId") String deviceId, @Param("brightness") Integer brightness, @Param("mode") String mode, @Param("now") Date now);

    int updatePowerState(@Param("deviceId") String deviceId, @Param("powerState") String powerState, @Param("now") Date now);

    int updatePrevTemplate(@Param("deviceId") String deviceId, @Param("prevTemplateId") String prevTemplateId);

    int updateGroup(@Param("deviceId") String deviceId, @Param("groupId") String groupId);

    int updateSensor(@Param("deviceId") String deviceId, @Param("sensorId") String sensorId);

    int clearGroupByGroupId(@Param("groupId") String groupId);

    int countByGroupId(@Param("groupId") String groupId);

    int deleteByDeviceId(String deviceId);

    int countByTemplateId(@Param("templateId") String templateId);

    int count();

    int countOnline();
}
