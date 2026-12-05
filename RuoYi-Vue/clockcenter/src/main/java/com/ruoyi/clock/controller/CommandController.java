package com.ruoyi.clock.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.clock.common.CommandAction;
import com.ruoyi.clock.common.ErrorCode;
import com.ruoyi.clock.domain.ClockTemplate;
import com.ruoyi.clock.domain.Command;
import com.ruoyi.clock.domain.Device;
import com.ruoyi.clock.domain.dto.ClockDto.CommandAckRequest;
import com.ruoyi.clock.domain.dto.ClockDto.CommandRequest;
import com.ruoyi.clock.domain.dto.ClockDto.CommandViewModel;
import com.ruoyi.clock.mapper.DeviceMapper;
import com.ruoyi.clock.service.CommandService;
import com.ruoyi.clock.service.DeviceService;
import com.ruoyi.clock.service.TemplateService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;

/**
 * 命令接口。
 *
 * @author clockcenter
 */
@RestController
@RequestMapping("/clock/command")
public class CommandController extends ClockBaseController
{
    private final CommandService commandService;

    private final DeviceService deviceService;

    private final TemplateService templateService;

    private final DeviceMapper deviceMapper;

    public CommandController(CommandService commandService, DeviceService deviceService,
            TemplateService templateService, DeviceMapper deviceMapper)
    {
        this.commandService = commandService;
        this.deviceService = deviceService;
        this.templateService = templateService;
        this.deviceMapper = deviceMapper;
    }

    /** 下发命令（管理端）。 */
    @PreAuthorize("@ss.hasPermi('clock:command:add')")
    @Log(title = "命令管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult create(@RequestBody CommandRequest request)
    {
        CommandService.CreateResult r = commandService.create(request);
        if (r.code == ErrorCode.OK)
        {
            return success(toView(r.data));
        }
        return error(ErrorCode.getMessage(r.code));
    }

    /** 按组批量下发命令（管理端）。body: {groupId, action, params, timeoutSeconds}。 */
    @PreAuthorize("@ss.hasPermi('clock:command:add')")
    @Log(title = "命令管理", businessType = BusinessType.INSERT)
    @PostMapping("/batch")
    public AjaxResult batch(@RequestBody Map<String, Object> body)
    {
        String groupId = body == null ? null : (String) body.get("groupId");
        if (isBlank(groupId))
        {
            return error(ErrorCode.getMessage(ErrorCode.BAD_REQUEST));
        }
        List<Device> devices = deviceMapper.selectByGroupId(groupId);
        if (devices.isEmpty())
        {
            return error("分组不存在或组内没有设备");
        }

        String action = body.get("action") == null ? null : String.valueOf(body.get("action"));
        Object paramsObj = body.get("params");
        Map<String, Object> params = paramsObj instanceof Map ? (Map<String, Object>) paramsObj : null;
        int timeout = body.get("timeoutSeconds") instanceof Number
                ? ((Number) body.get("timeoutSeconds")).intValue() : 30;

        int ok = 0;
        List<Map<String, Object>> failed = new ArrayList<>();
        for (Device d : devices)
        {
            CommandRequest req = new CommandRequest();
            req.deviceId = d.getDeviceId();
            req.action = action;
            req.params = params;
            req.timeoutSeconds = timeout;
            CommandService.CreateResult r = commandService.create(req);
            if (r.code == ErrorCode.OK)
            {
                ok++;
            }
            else
            {
                Map<String, Object> f = new HashMap<>();
                f.put("deviceId", d.getDeviceId());
                f.put("message", ErrorCode.getMessage(r.code));
                failed.add(f);
            }
        }

        Map<String, Object> data = new HashMap<>();
        data.put("total", devices.size());
        data.put("success", ok);
        data.put("failed", failed);
        return success(data);
    }

    private static boolean isBlank(String s)
    {
        return s == null || s.trim().isEmpty();
    }

    /** 命令列表（管理端）。 */
    @PreAuthorize("@ss.hasPermi('clock:command:list')")
    @GetMapping("/list")
    public AjaxResult list(@RequestParam(required = false) String deviceId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "100") int limit)
    {
        List<Command> list = commandService.list(deviceId, status, limit);
        List<CommandViewModel> view = new ArrayList<>();
        for (Command c : list)
        {
            view.add(toView(c));
        }
        return success(view);
    }

    /** 命令详情（管理端）。 */
    @PreAuthorize("@ss.hasPermi('clock:command:query')")
    @GetMapping("/{commandId}")
    public AjaxResult get(@PathVariable String commandId)
    {
        Command c = commandService.get(commandId);
        return c == null ? error(ErrorCode.getMessage(ErrorCode.NOT_FOUND)) : success(toView(c));
    }

    /** 删除命令（管理端）。 */
    @PreAuthorize("@ss.hasPermi('clock:command:remove')")
    @Log(title = "命令管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{commandId}")
    public AjaxResult delete(@PathVariable String commandId)
    {
        int code = commandService.delete(commandId);
        if (code == ErrorCode.OK)
        {
            return success();
        }
        return error(ErrorCode.getMessage(code));
    }

    /** 清空所有命令（管理端）。 */
    @PreAuthorize("@ss.hasPermi('clock:command:remove')")
    @Log(title = "命令管理", businessType = BusinessType.CLEAN)
    @DeleteMapping("/clean")
    public AjaxResult deleteAll()
    {
        int count = commandService.deleteAll();
        Map<String, Object> data = new HashMap<>();
        data.put("deleted", count);
        return success(data);
    }

    /** 标记命令已下发（管理端/网关代理）。 */
    @PreAuthorize("@ss.hasPermi('clock:command:edit')")
    @PostMapping("/{commandId}/deliver")
    public AjaxResult deliver(@PathVariable String commandId)
    {
        int code = commandService.markDelivered(commandId);
        return code == ErrorCode.OK ? success() : error(ErrorCode.getMessage(code));
    }

    /** 设备命令回执（设备直连，Header X-Device-Id + X-Device-Secret 鉴权）。 */
    @PostMapping("/{commandId}/ack")
    public AjaxResult ack(@PathVariable String commandId, @RequestBody CommandAckRequest request,
            @RequestHeader(value = "X-Device-Id", required = false) String deviceId,
            @RequestHeader(value = "X-Device-Secret", required = false) String secret)
    {
        int code = deviceService.verifySecret(deviceId, secret);
        if (code != ErrorCode.OK)
        {
            return error(ErrorCode.getMessage(code));
        }
        Command command = commandService.get(commandId);
        if (command == null)
        {
            return error(ErrorCode.getMessage(ErrorCode.NOT_FOUND));
        }
        if (!command.getDeviceId().equals(deviceId))
        {
            return error(ErrorCode.getMessage(ErrorCode.FORBIDDEN));
        }
        int ackCode = commandService.ack(commandId, request);
        return ackCode == ErrorCode.OK ? success() : error(ErrorCode.getMessage(ackCode));
    }

    /** 设备轮询拉取待执行命令（设备直连，Header X-Device-Id + X-Device-Secret）。 */
    @GetMapping("/poll")
    public AjaxResult poll(
            @RequestHeader(value = "X-Device-Id", required = false) String deviceId,
            @RequestHeader(value = "X-Device-Secret", required = false) String secret)
    {
        int code = deviceService.verifySecret(deviceId, secret);
        if (code != ErrorCode.OK)
        {
            return error(ErrorCode.getMessage(code));
        }
        List<Command> commands = commandService.poll(deviceId);
        List<CommandViewModel> views = new ArrayList<>();
        for (Command c : commands)
        {
            CommandViewModel v = toView(c);
            if (CommandAction.SWITCH_TEMPLATE.equals(c.getAction()) && v.params != null
                    && v.params.get("templateId") != null)
            {
                String templateId = String.valueOf(v.params.get("templateId"));
                if (templateId != null && !templateId.isEmpty())
                {
                    ClockTemplate tpl = templateService.get(templateId);
                    if (tpl != null)
                    {
                        String layout = tpl.getLayoutJson();
                        Object ntObj = v.params.get("noticeTitle");
                        Object ncObj = v.params.get("noticeContent");
                        if (ntObj != null || ncObj != null)
                        {
                            layout = applyNoticeOverride(layout,
                                    ntObj == null ? null : String.valueOf(ntObj),
                                    ncObj == null ? null : String.valueOf(ncObj));
                        }
                        v.params.put("layoutJson", layout);
                    }
                }
            }
            views.add(v);
        }
        return success(views);
    }

    /** 把 layoutJson 中 notice 组件的标题/内容替换为命令携带的覆盖值。 */
    private static String applyNoticeOverride(String layoutJson, String title, String content)
    {
        try
        {
            JSONObject node = JSON.parseObject(layoutJson);
            Object widgetsObj = node.get("widgets");
            if (!(widgetsObj instanceof JSONArray))
            {
                return layoutJson;
            }
            JSONArray widgets = (JSONArray) widgetsObj;
            for (int i = 0; i < widgets.size(); i++)
            {
                JSONObject w = widgets.getJSONObject(i);
                if (!"notice".equals(w.getString("type")))
                {
                    continue;
                }
                JSONObject props = w.getJSONObject("props");
                if (props == null)
                {
                    props = new JSONObject();
                    w.put("props", props);
                }
                if (title != null)
                {
                    props.put("title", title);
                }
                if (content != null)
                {
                    props.put("content", content);
                }
            }
            return node.toJSONString();
        }
        catch (Exception e)
        {
            return layoutJson;
        }
    }

    private static CommandViewModel toView(Command c)
    {
        CommandViewModel v = new CommandViewModel();
        v.commandId = c.getCommandId();
        v.deviceId = c.getDeviceId();
        v.action = c.getAction();
        // 参数 JSON 解析容错：历史坏数据（手工插库转义不当）不能拖垮整个命令列表
        try
        {
            v.params = c.getParamsJson() == null ? null : JSON.parseObject(c.getParamsJson());
        }
        catch (Exception e)
        {
            v.params = null;
        }
        v.status = c.getStatus();
        v.errorCode = c.getErrorCode();
        v.ackMessage = c.getAckMessage();
        v.timeoutSeconds = c.getTimeoutSeconds();
        v.createdAt = c.getCreatedAt();
        v.deliveredAt = c.getDeliveredAt();
        v.ackedAt = c.getAckedAt();
        return v;
    }
}
