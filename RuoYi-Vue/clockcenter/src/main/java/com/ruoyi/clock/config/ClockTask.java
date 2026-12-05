package com.ruoyi.clock.config;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.ruoyi.clock.common.CommandAction;
import com.ruoyi.clock.domain.Device;
import com.ruoyi.clock.domain.PowerSchedule;
import com.ruoyi.clock.domain.dto.ClockDto.CommandRequest;
import com.ruoyi.clock.mapper.DeviceMapper;
import com.ruoyi.clock.mapper.PowerScheduleMapper;
import com.ruoyi.clock.mapper.SensorMapper;
import com.ruoyi.clock.service.CommandService;
import com.ruoyi.clock.service.DeviceService;

/**
 * ClockCenter 后台任务：命令超时扫描 + 设备心跳超时扫描 + 定时开关机 + 温湿度历史清理。
 * 对应 .NET 版的 CommandTimeoutService / DeviceHeartbeatService（BackgroundService 模式）。
 *
 * @author clockcenter
 */
@Component
public class ClockTask
{
    private static final Logger log = LoggerFactory.getLogger(ClockTask.class);

    /** 温湿度历史数据保留天数。 */
    private static final int SENSOR_HISTORY_KEEP_DAYS = 7;

    private final CommandService commandService;

    private final DeviceService deviceService;

    private final PowerScheduleMapper powerScheduleMapper;

    private final DeviceMapper deviceMapper;

    private final SensorMapper sensorMapper;

    private final com.ruoyi.clock.service.PlaylistService playlistService;

    public ClockTask(CommandService commandService, DeviceService deviceService,
            PowerScheduleMapper powerScheduleMapper, DeviceMapper deviceMapper,
            SensorMapper sensorMapper, com.ruoyi.clock.service.PlaylistService playlistService)
    {
        this.commandService = commandService;
        this.deviceService = deviceService;
        this.powerScheduleMapper = powerScheduleMapper;
        this.deviceMapper = deviceMapper;
        this.sensorMapper = sensorMapper;
        this.playlistService = playlistService;
    }

    /** 每天凌晨 2:10 清理 7 天前的温湿度历史数据，控制 sensor_reading 表增长。 */
    @Scheduled(cron = "0 10 2 * * ?")
    public void cleanSensorHistory()
    {
        try
        {
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DAY_OF_MONTH, -SENSOR_HISTORY_KEEP_DAYS);
            int count = sensorMapper.deleteReadingOlderThan(cal.getTime());
            if (count > 0)
            {
                log.info("温湿度历史清理完成：删除 {} 条（保留 {} 天）", count, SENSOR_HISTORY_KEEP_DAYS);
            }
        }
        catch (Exception e)
        {
            log.error("温湿度历史清理失败", e);
        }
    }

    /** 每 30 秒扫描超时命令（pending/delivered 超过时限未回执 → timeout）。 */
    @Scheduled(fixedRate = 30000)
    public void expireTimeoutCommands()
    {
        try
        {
            int count = commandService.expireTimeout();
            if (count > 0)
            {
                log.info("已将 {} 条超时命令置为 timeout", count);
            }
        }
        catch (Exception e)
        {
            log.error("扫描超时命令失败", e);
        }
    }

    /** 每 10 秒扫描心跳超时的设备，置为离线并生成告警（配合 10s 离线阈值）。 */
    @Scheduled(fixedRate = 10000)
    public void expireOfflineDevices()
    {
        try
        {
            int count = deviceService.expireOffline();
            if (count > 0)
            {
                log.info("已将 {} 台心跳超时设备置为离线", count);
            }
        }
        catch (Exception e)
        {
            log.error("扫描心跳超时设备失败", e);
        }
    }

    /** 每分钟整点检查定时开关机：到点且电源状态不符才下发命令（状态更新防重复）。 */
    @Scheduled(cron = "0 * * * * ?")
    public void checkPowerSchedules()
    {
        try
        {
            int count = applyPowerSchedules();
            if (count > 0)
            {
                log.info("定时开关机已下发 {} 条命令", count);
            }
        }
        catch (Exception e)
        {
            log.error("定时开关机检查失败", e);
        }
    }

    /** 每 10 秒检查节目单轮播：当前时刻命中节目项且与上次下发不同 → 自动切换模板。 */
    @Scheduled(fixedRate = 10000)
    public void checkPlaylists()
    {
        try
        {
            int count = playlistService.scan();
            if (count > 0)
            {
                log.info("节目单轮播已下发 {} 条命令", count);
            }
        }
        catch (Exception e)
        {
            log.error("节目单轮播检查失败", e);
        }
    }

    /** 检查当前时刻是否有设备需要自动开关机。返回下发的命令数。 */
    private int applyPowerSchedules()
    {
        String now = new SimpleDateFormat("HH:mm").format(new Date());
        Calendar cal = Calendar.getInstance();
        // Java DAY_OF_WEEK: 1=周日 2=周一 ... 7=周六 → 转成 1=周一 ... 7=周日
        int dow = ((cal.get(Calendar.DAY_OF_WEEK) + 5) % 7) + 1;

        List<PowerSchedule> schedules = powerScheduleMapper.selectByDayOfWeek(dow);
        int count = 0;
        for (PowerSchedule s : schedules)
        {
            Device d = deviceMapper.selectByDeviceId(s.getDeviceId());
            if (d == null || d.getStatus() == null || d.getStatus() != 1)
            {
                continue;
            }
            // 到开机时间且当前不是开机状态 → 下发开机
            if (now.equals(s.getPowerOnTime()) && !"on".equals(d.getPowerState()))
            {
                sendCommand(s.getDeviceId(), CommandAction.POWER_ON);
                count++;
            }
            // 到关机时间且当前不是关机状态 → 下发关机
            if (now.equals(s.getPowerOffTime()) && !"off".equals(d.getPowerState()))
            {
                sendCommand(s.getDeviceId(), CommandAction.POWER_OFF);
                count++;
            }
        }
        return count;
    }

    private void sendCommand(String deviceId, String action)
    {
        CommandRequest req = new CommandRequest();
        req.deviceId = deviceId;
        req.action = action;
        commandService.create(req);
    }
}
