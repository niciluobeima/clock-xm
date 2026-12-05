package com.ruoyi.clock.controller;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.alibaba.fastjson2.JSON;
import com.ruoyi.clock.common.CommandAction;
import com.ruoyi.clock.common.CommandStatus;
import com.ruoyi.clock.common.ErrorCode;
import com.ruoyi.clock.domain.Command;
import com.ruoyi.clock.domain.Device;
import com.ruoyi.clock.domain.dto.ClockDto.BroadcastRequest;
import com.ruoyi.clock.mapper.CommandMapper;
import com.ruoyi.clock.mapper.DeviceMapper;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;

/**
 * 实时广播：向一台或多台（默认全部）设备批量下发通知。
 *
 * @author clockcenter
 */
@RestController
@RequestMapping("/clock/broadcast")
public class BroadcastController extends ClockBaseController
{
    private final DeviceMapper deviceMapper;

    private final CommandMapper commandMapper;

    public BroadcastController(DeviceMapper deviceMapper, CommandMapper commandMapper)
    {
        this.deviceMapper = deviceMapper;
        this.commandMapper = commandMapper;
    }

    @PreAuthorize("@ss.hasPermi('clock:broadcast:add')")
    @Log(title = "实时广播", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult broadcast(@RequestBody BroadcastRequest request)
    {
        if (request.content == null || request.content.trim().isEmpty())
        {
            return error(ErrorCode.getMessage(ErrorCode.BAD_REQUEST));
        }

        List<Device> devices = deviceMapper.selectByStatus(1);
        List<String> deviceIds = filterDeviceIds(devices, request.deviceIds);
        if (deviceIds.isEmpty())
        {
            return error(ErrorCode.getMessage(ErrorCode.DEVICE_NOT_FOUND));
        }

        Date now = new Date();
        for (String id : deviceIds)
        {
            Command command = new Command();
            command.setCommandId("cmd-" + shortUuid());
            command.setDeviceId(id);
            command.setAction(CommandAction.SEND_NOTICE);
            Map<String, Object> params = new HashMap<>();
            params.put("content", request.content);
            if (request.fontSize != null && request.fontSize > 0)
            {
                params.put("fontSize", request.fontSize);
            }
            command.setParamsJson(JSON.toJSONString(params));
            command.setStatus(CommandStatus.PENDING);
            command.setTimeoutSeconds(30);
            command.setCreatedAt(now);
            commandMapper.insert(command);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("count", deviceIds.size());
        data.put("deviceIds", deviceIds);
        return success(data);
    }

    /** 停止广播：向全部（或指定）设备下发"停止通知"命令（只停广播，不影响倒计时）。 */
    @PreAuthorize("@ss.hasPermi('clock:broadcast:add')")
    @Log(title = "实时广播", businessType = BusinessType.OTHER)
    @PostMapping("/stop")
    public AjaxResult stop(@RequestBody BroadcastRequest request)
    {
        List<Device> devices = deviceMapper.selectByStatus(1);
        List<String> deviceIds = filterDeviceIds(devices, request.deviceIds);
        if (deviceIds.isEmpty())
        {
            return error(ErrorCode.getMessage(ErrorCode.DEVICE_NOT_FOUND));
        }

        Date now = new Date();
        for (String id : deviceIds)
        {
            Command command = new Command();
            command.setCommandId("cmd-" + shortUuid());
            command.setDeviceId(id);
            command.setAction(CommandAction.STOP_NOTICE);
            command.setStatus(CommandStatus.PENDING);
            command.setTimeoutSeconds(30);
            command.setCreatedAt(now);
            commandMapper.insert(command);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("count", deviceIds.size());
        data.put("deviceIds", deviceIds);
        return success(data);
    }

    /** 停止倒计时：向全部（或指定）设备下发"停止倒计时"命令（只停倒计时，不影响广播）。 */
    @PreAuthorize("@ss.hasPermi('clock:broadcast:add')")
    @Log(title = "实时广播", businessType = BusinessType.OTHER)
    @PostMapping("/stop-countdown")
    public AjaxResult stopCountdown(@RequestBody BroadcastRequest request)
    {
        List<Device> devices = deviceMapper.selectByStatus(1);
        List<String> deviceIds = filterDeviceIds(devices, request.deviceIds);
        if (deviceIds.isEmpty())
        {
            return error(ErrorCode.getMessage(ErrorCode.DEVICE_NOT_FOUND));
        }

        Date now = new Date();
        for (String id : deviceIds)
        {
            Command command = new Command();
            command.setCommandId("cmd-" + shortUuid());
            command.setDeviceId(id);
            command.setAction(CommandAction.STOP_COUNTDOWN);
            command.setStatus(CommandStatus.PENDING);
            command.setTimeoutSeconds(30);
            command.setCreatedAt(now);
            commandMapper.insert(command);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("count", deviceIds.size());
        data.put("deviceIds", deviceIds);
        return success(data);
    }

    /** 倒计时广播：向一台或多台（默认全部）设备批量下发倒计时。 */
    @PreAuthorize("@ss.hasPermi('clock:broadcast:add')")
    @Log(title = "实时广播", businessType = BusinessType.INSERT)
    @PostMapping("/countdown")
    public AjaxResult countdown(@RequestBody BroadcastRequest request)
    {
        if (request.targetTime == null || request.targetTime.trim().isEmpty())
        {
            return error(ErrorCode.getMessage(ErrorCode.BAD_REQUEST));
        }

        List<Device> devices = deviceMapper.selectByStatus(1);
        List<String> deviceIds = filterDeviceIds(devices, request.deviceIds);
        if (deviceIds.isEmpty())
        {
            return error(ErrorCode.getMessage(ErrorCode.DEVICE_NOT_FOUND));
        }

        Date now = new Date();
        for (String id : deviceIds)
        {
            Command command = new Command();
            command.setCommandId("cmd-" + shortUuid());
            command.setDeviceId(id);
            command.setAction(CommandAction.SET_COUNTDOWN);
            Map<String, Object> params = new HashMap<>();
            params.put("targetTime", request.targetTime.trim());
            if (request.title != null && !request.title.trim().isEmpty())
            {
                params.put("title", request.title.trim());
            }
            if (request.titleFontSize != null && request.titleFontSize > 0)
            {
                params.put("titleFontSize", request.titleFontSize);
            }
            command.setParamsJson(JSON.toJSONString(params));
            command.setStatus(CommandStatus.PENDING);
            command.setTimeoutSeconds(30);
            command.setCreatedAt(now);
            commandMapper.insert(command);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("count", deviceIds.size());
        data.put("deviceIds", deviceIds);
        return success(data);
    }

    private static List<String> filterDeviceIds(List<Device> devices, List<String> requested)
    {
        List<String> result = new ArrayList<>();
        for (Device d : devices)
        {
            if (requested != null && !requested.isEmpty() && !requested.contains(d.getDeviceId()))
            {
                continue;
            }
            result.add(d.getDeviceId());
        }
        return result;
    }

    private static String shortUuid()
    {
        String u = UUID.randomUUID().toString().replace("-", "");
        return u.substring(0, 12);
    }
}
