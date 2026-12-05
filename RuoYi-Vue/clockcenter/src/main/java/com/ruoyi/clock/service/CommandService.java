package com.ruoyi.clock.service;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.clock.common.CommandAction;
import com.ruoyi.clock.common.CommandStatus;
import com.ruoyi.clock.common.ErrorCode;
import com.ruoyi.clock.domain.Command;
import com.ruoyi.clock.domain.Device;
import com.ruoyi.clock.domain.dto.ClockDto.CommandAckRequest;
import com.ruoyi.clock.domain.dto.ClockDto.CommandRequest;
import com.ruoyi.clock.mapper.ClockTemplateMapper;
import com.ruoyi.clock.mapper.CommandMapper;
import com.ruoyi.clock.mapper.DeviceMapper;

/**
 * 命令服务。
 *
 * @author clockcenter
 */
@Service
public class CommandService
{
    private final CommandMapper commandMapper;

    private final DeviceMapper deviceMapper;

    private final ClockTemplateMapper templateMapper;

    public CommandService(CommandMapper commandMapper, DeviceMapper deviceMapper, ClockTemplateMapper templateMapper)
    {
        this.commandMapper = commandMapper;
        this.deviceMapper = deviceMapper;
        this.templateMapper = templateMapper;
    }

    /** 下发命令：创建 pending 命令。 */
    public CreateResult create(CommandRequest request)
    {
        CreateResult result = new CreateResult();
        String deviceId = request.deviceId == null ? null : request.deviceId.trim();
        String action = request.action == null ? null : request.action.trim();

        if (isBlank(deviceId) || isBlank(action))
        {
            result.code = ErrorCode.BAD_REQUEST;
            return result;
        }
        if (!CommandAction.isValid(action))
        {
            result.code = ErrorCode.COMMAND_ACTION_INVALID;
            return result;
        }

        Device device = deviceMapper.selectByDeviceId(deviceId);
        if (device == null)
        {
            result.code = ErrorCode.DEVICE_NOT_FOUND;
            return result;
        }
        if (device.getStatus() == null || device.getStatus() != 1)
        {
            result.code = ErrorCode.CREDENTIAL_DISABLED;
            return result;
        }

        // 切换模板：校验目标模板存在
        if (CommandAction.SWITCH_TEMPLATE.equals(action))
        {
            String tid = stringParam(request.params, "templateId");
            if (isBlank(tid))
            {
                result.code = ErrorCode.BAD_REQUEST;
                return result;
            }
            if (templateMapper.existsByTemplateId(tid) == 0)
            {
                result.code = ErrorCode.TEMPLATE_NOT_FOUND;
                return result;
            }
        }

        Command command = new Command();
        command.setCommandId("cmd-" + shortUuid());
        command.setDeviceId(deviceId);
        command.setAction(action);
        command.setParamsJson(request.params == null ? null : JSON.toJSONString(request.params));
        command.setStatus(CommandStatus.PENDING);
        command.setTimeoutSeconds(request.timeoutSeconds != null && request.timeoutSeconds > 0 ? request.timeoutSeconds : 30);
        command.setCreatedAt(new Date());
        commandMapper.insert(command);

        // 亮度调节：同步保存设备亮度（平台记录每台设备的亮度期望值）
        if (CommandAction.SET_BRIGHTNESS.equals(action))
        {
            Object lv = request.params == null ? null : request.params.get("level");
            if (lv instanceof Number)
            {
                int level = ((Number) lv).intValue();
                String mode = stringParam(request.params, "mode");
                deviceMapper.updateBrightness(deviceId, level, isBlank(mode) ? "manual" : mode, new Date());
            }
        }

        // 电源状态：开机/关机/重启 同步更新设备电源状态
        if (CommandAction.POWER_ON.equals(action))
        {
            deviceMapper.updatePowerState(deviceId, "on", new Date());
        }
        else if (CommandAction.POWER_OFF.equals(action))
        {
            deviceMapper.updatePowerState(deviceId, "off", new Date());
        }
        else if (CommandAction.REBOOT.equals(action))
        {
            deviceMapper.updatePowerState(deviceId, "rebooting", new Date());
        }

        result.data = command;
        result.code = ErrorCode.OK;
        return result;
    }

    public Command get(String commandId)
    {
        return commandMapper.selectByCommandId(commandId);
    }

    public List<Command> list(String deviceId, String status, int limit)
    {
        int l = Math.max(1, Math.min(limit, 500));
        return commandMapper.selectList(isBlank(deviceId) ? null : deviceId, isBlank(status) ? null : status, l);
    }

    /** 删除命令（管理端）。 */
    public int delete(String commandId)
    {
        Command command = commandMapper.selectByCommandId(commandId);
        if (command == null)
        {
            return ErrorCode.NOT_FOUND;
        }
        commandMapper.deleteByCommandId(commandId);
        return ErrorCode.OK;
    }

    /** 清空所有命令（管理端）。返回删除条数。 */
    public int deleteAll()
    {
        return commandMapper.deleteAll();
    }

    /** 标记命令已下发（模拟设备收到）。 */
    public int markDelivered(String commandId)
    {
        Command command = commandMapper.selectByCommandId(commandId);
        if (command == null)
        {
            return ErrorCode.NOT_FOUND;
        }
        if (!CommandStatus.PENDING.equals(command.getStatus()))
        {
            return ErrorCode.CONFLICT;
        }
        commandMapper.updateDelivered(commandId, new Date());
        return ErrorCode.OK;
    }

    /** 设备轮询拉取待执行命令，并标记为 delivered。 */
    public List<Command> poll(String deviceId)
    {
        List<Command> commands = commandMapper.selectPendingByDevice(deviceId);
        if (!commands.isEmpty())
        {
            Date now = new Date();
            for (Command c : commands)
            {
                commandMapper.updateDelivered(c.getCommandId(), now);
            }
        }
        return commands;
    }

    /** 设备回执：acked / failed。 */
    public int ack(String commandId, CommandAckRequest request)
    {
        Command command = commandMapper.selectByCommandId(commandId);
        if (command == null)
        {
            return ErrorCode.NOT_FOUND;
        }
        String status = command.getStatus();
        if (CommandStatus.ACKED.equals(status) || CommandStatus.FAILED.equals(status) || CommandStatus.TIMEOUT.equals(status))
        {
            return ErrorCode.CONFLICT;
        }

        String ackStatus = CommandStatus.FAILED.equals(request.status) ? CommandStatus.FAILED : CommandStatus.ACKED;
        command.setStatus(ackStatus);
        command.setErrorCode(request.errorCode == null ? 0 : request.errorCode);
        command.setAckMessage(request.message);
        command.setAckedAt(new Date());
        commandMapper.updateAck(command);

        // 切模板成功 → 更新设备当前模板
        if (CommandStatus.ACKED.equals(ackStatus) && CommandAction.SWITCH_TEMPLATE.equals(command.getAction()))
        {
            String tid = stringParamJson(command.getParamsJson(), "templateId");
            if (!isBlank(tid))
            {
                deviceMapper.updateCurrentTemplate(command.getDeviceId(), tid, new Date());
            }
        }

        // 亮度回执成功 → 用设备实际亮度回写（双向同步：设备回执带真实背光值）
        if (CommandStatus.ACKED.equals(ackStatus) && CommandAction.SET_BRIGHTNESS.equals(command.getAction())
                && request.brightness != null)
        {
            int actual = Math.max(0, Math.min(100, request.brightness));
            deviceMapper.updateBrightness(command.getDeviceId(), actual, "manual", new Date());
        }
        return ErrorCode.OK;
    }

    /** 扫描超时命令（pending/delivered 超过时限未回执 → timeout）。 */
    public int expireTimeout()
    {
        Date now = new Date();
        List<Command> expired = commandMapper.selectExpired(now);
        for (Command command : expired)
        {
            Command update = new Command();
            update.setCommandId(command.getCommandId());
            update.setStatus(CommandStatus.TIMEOUT);
            update.setErrorCode(ErrorCode.COMMAND_TIMEOUT);
            update.setAckMessage("命令超时未回执");
            commandMapper.updateTimeout(update);
        }
        return expired.size();
    }

    private static String stringParam(Map<String, Object> params, String key)
    {
        if (params == null)
        {
            return null;
        }
        Object v = params.get(key);
        return v == null ? null : v.toString();
    }

    private static String stringParamJson(String paramsJson, String key)
    {
        if (paramsJson == null)
        {
            return null;
        }
        try
        {
            JSONObject obj = JSON.parseObject(paramsJson);
            Object v = obj.get(key);
            return v == null ? null : v.toString();
        }
        catch (Exception e)
        {
            return null;
        }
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

    public static class CreateResult
    {
        public Command data;
        public int code;
    }
}
