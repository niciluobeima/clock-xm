package com.ruoyi.clock.controller;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruoyi.clock.common.ErrorCode;
import com.ruoyi.clock.domain.Device;
import com.ruoyi.clock.domain.PowerSchedule;
import com.ruoyi.clock.domain.dto.ClockDto.PowerScheduleItem;
import com.ruoyi.clock.domain.dto.ClockDto.PowerScheduleRequest;
import com.ruoyi.clock.mapper.DeviceMapper;
import com.ruoyi.clock.mapper.PowerScheduleMapper;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;

/**
 * 设备定时开关机（按星期几设置，平台到点自动下发开关机命令）。
 *
 * @author clockcenter
 */
@RestController
@RequestMapping("/clock/device")
public class PowerScheduleController extends ClockBaseController
{
    private final PowerScheduleMapper scheduleMapper;

    private final DeviceMapper deviceMapper;

    public PowerScheduleController(PowerScheduleMapper scheduleMapper, DeviceMapper deviceMapper)
    {
        this.scheduleMapper = scheduleMapper;
        this.deviceMapper = deviceMapper;
    }

    /** 查询设备定时开关机设置（固定返回一周 7 天，未设置的为 null）。 */
    @PreAuthorize("@ss.hasPermi('clock:device:query')")
    @GetMapping("/{deviceId}/power-schedule")
    public AjaxResult get(@PathVariable String deviceId)
    {
        List<PowerSchedule> list = scheduleMapper.selectByDeviceId(deviceId);
        List<PowerScheduleItem> result = new ArrayList<>();
        for (int d = 1; d <= 7; d++)
        {
            PowerScheduleItem item = new PowerScheduleItem();
            item.dayOfWeek = d;
            for (PowerSchedule s : list)
            {
                if (s.getDayOfWeek() != null && s.getDayOfWeek() == d)
                {
                    item.powerOnTime = s.getPowerOnTime();
                    item.powerOffTime = s.getPowerOffTime();
                    break;
                }
            }
            result.add(item);
        }
        return success(result);
    }

    /** 保存设备定时开关机设置（整体替换一周 7 天，两个时间都为空的当天不存）。 */
    @PreAuthorize("@ss.hasPermi('clock:device:edit')")
    @Log(title = "定时开关机", businessType = BusinessType.UPDATE)
    @PutMapping("/{deviceId}/power-schedule")
    public AjaxResult save(@PathVariable String deviceId, @RequestBody PowerScheduleRequest request)
    {
        Device device = deviceMapper.selectByDeviceId(deviceId);
        if (device == null)
        {
            return error(ErrorCode.getMessage(ErrorCode.DEVICE_NOT_FOUND));
        }

        Date now = new Date();
        scheduleMapper.deleteByDeviceId(deviceId);
        if (request != null && request.schedules != null)
        {
            for (PowerScheduleItem item : request.schedules)
            {
                if (item.dayOfWeek < 1 || item.dayOfWeek > 7)
                {
                    continue;
                }
                String on = blankToNull(item.powerOnTime);
                String off = blankToNull(item.powerOffTime);
                if (on == null && off == null)
                {
                    continue;
                }
                PowerSchedule s = new PowerSchedule();
                s.setDeviceId(deviceId);
                s.setDayOfWeek(item.dayOfWeek);
                s.setPowerOnTime(on);
                s.setPowerOffTime(off);
                s.setCreatedAt(now);
                s.setUpdatedAt(now);
                scheduleMapper.insert(s);
            }
        }
        return success();
    }

    private static String blankToNull(String s)
    {
        if (s == null)
        {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
