package com.ruoyi.clock.mapper;

import java.util.Date;
import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.ruoyi.clock.domain.UpgradeTask;

/**
 * 升级任务 Mapper。
 *
 * @author clockcenter
 */
public interface UpgradeTaskMapper
{
    List<UpgradeTask> selectList(@Param("deviceId") String deviceId);

    UpgradeTask selectByTaskId(@Param("taskId") String taskId);

    List<UpgradeTask> selectPendingByDeviceId(@Param("deviceId") String deviceId);

    int insert(UpgradeTask task);

    int updateStatus(@Param("taskId") String taskId, @Param("status") String status, @Param("message") String message, @Param("now") Date now);

    int deleteByTaskId(@Param("taskId") String taskId);
}
