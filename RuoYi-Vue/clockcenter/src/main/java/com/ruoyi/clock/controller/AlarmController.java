package com.ruoyi.clock.controller;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruoyi.clock.common.ErrorCode;
import com.ruoyi.clock.domain.Alarm;
import com.ruoyi.clock.domain.dto.ClockDto.AlarmRequest;
import com.ruoyi.clock.mapper.AlarmMapper;
import com.ruoyi.common.core.domain.AjaxResult;

/**
 * 设备告警。
 *
 * @author clockcenter
 */
@RestController
@RequestMapping("/clock/alarm")
public class AlarmController extends ClockBaseController
{
    private final AlarmMapper alarmMapper;

    public AlarmController(AlarmMapper alarmMapper)
    {
        this.alarmMapper = alarmMapper;
    }

    @PreAuthorize("@ss.hasPermi('clock:alarm:list')")
    @GetMapping("/list")
    public AjaxResult list(@RequestParam(required = false) String deviceId,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "100") int limit)
    {
        int l = Math.max(1, Math.min(limit, 500));
        return success(alarmMapper.selectList(blankToNull(deviceId), status, l));
    }

    @PreAuthorize("@ss.hasPermi('clock:alarm:add')")
    @PostMapping
    public AjaxResult create(@RequestBody AlarmRequest request)
    {
        if (isBlank(request.deviceId) || isBlank(request.message))
        {
            return error(ErrorCode.getMessage(ErrorCode.BAD_REQUEST));
        }
        Alarm alarm = new Alarm();
        alarm.setAlarmId("alarm-" + shortUuid());
        alarm.setDeviceId(request.deviceId);
        alarm.setType(request.type);
        alarm.setLevel(request.level);
        alarm.setMessage(request.message);
        alarm.setStatus(0);
        alarm.setCreatedAt(new Date());
        alarmMapper.insert(alarm);
        return success(alarm);
    }

    @PreAuthorize("@ss.hasPermi('clock:alarm:edit')")
    @PutMapping("/{alarmId}/handle")
    public AjaxResult handle(@PathVariable String alarmId)
    {
        Alarm alarm = alarmMapper.selectByAlarmId(alarmId);
        if (alarm == null)
        {
            return error(ErrorCode.getMessage(ErrorCode.NOT_FOUND));
        }
        alarmMapper.updateStatus(alarmId, 1);
        return success();
    }

    @PreAuthorize("@ss.hasPermi('clock:alarm:remove')")
    @DeleteMapping("/{alarmId}")
    public AjaxResult delete(@PathVariable String alarmId)
    {
        int n = alarmMapper.deleteByAlarmId(alarmId);
        return n > 0 ? success() : error(ErrorCode.getMessage(ErrorCode.NOT_FOUND));
    }

    @PreAuthorize("@ss.hasPermi('clock:alarm:remove')")
    @DeleteMapping("/clean")
    public AjaxResult deleteAll()
    {
        int n = alarmMapper.deleteAll();
        Map<String, Object> data = new HashMap<>();
        data.put("deleted", n);
        return success(data);
    }

    private static String blankToNull(String s)
    {
        return isBlank(s) ? null : s;
    }

    private static boolean isBlank(String s)
    {
        return s == null || s.trim().isEmpty();
    }

    private static String shortUuid()
    {
        String u = UUID.randomUUID().toString().replace("-", "");
        return u.substring(0, 12);
    }
}
