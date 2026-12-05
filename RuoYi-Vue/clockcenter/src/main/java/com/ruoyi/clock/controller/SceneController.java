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
import org.springframework.web.bind.annotation.RestController;

import com.alibaba.fastjson2.JSON;
import com.ruoyi.clock.common.CommandAction;
import com.ruoyi.clock.common.CommandStatus;
import com.ruoyi.clock.common.ErrorCode;
import com.ruoyi.clock.domain.Command;
import com.ruoyi.clock.domain.Device;
import com.ruoyi.clock.domain.Scene;
import com.ruoyi.clock.domain.SceneDevice;
import com.ruoyi.clock.domain.dto.ClockDto.DeviceTemplate;
import com.ruoyi.clock.domain.dto.ClockDto.SceneRequest;
import com.ruoyi.clock.mapper.CommandMapper;
import com.ruoyi.clock.mapper.DeviceMapper;
import com.ruoyi.clock.mapper.SceneMapper;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;

/**
 * 场景活动：一键切换整套显示策略。
 *
 * @author clockcenter
 */
@RestController
@RequestMapping("/clock/scene")
public class SceneController extends ClockBaseController
{
    private final SceneMapper sceneMapper;

    private final DeviceMapper deviceMapper;

    private final CommandMapper commandMapper;

    public SceneController(SceneMapper sceneMapper, DeviceMapper deviceMapper,
            CommandMapper commandMapper)
    {
        this.sceneMapper = sceneMapper;
        this.deviceMapper = deviceMapper;
        this.commandMapper = commandMapper;
    }

    @PreAuthorize("@ss.hasPermi('clock:scene:list')")
    @GetMapping("/list")
    public AjaxResult list()
    {
        List<Scene> scenes = sceneMapper.selectAll();
        for (Scene s : scenes)
        {
            s.setDevices(sceneMapper.selectDevicesBySceneId(s.getSceneId()));
        }
        return success(scenes);
    }

    @PreAuthorize("@ss.hasPermi('clock:scene:add')")
    @Log(title = "场景活动", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult create(@RequestBody SceneRequest request)
    {
        if (request.sceneName == null || request.sceneName.trim().isEmpty())
        {
            return error(ErrorCode.getMessage(ErrorCode.BAD_REQUEST));
        }
        Scene scene = new Scene();
        scene.setSceneId("scene-" + shortUuid());
        scene.setSceneName(request.sceneName.trim());
        scene.setTemplateId(request.templateId);
        scene.setRemark(request.remark);
        scene.setStatus(1);
        scene.setCreatedAt(new Date());
        scene.setUpdatedAt(new Date());
        sceneMapper.insert(scene);
        saveDevices(scene.getSceneId(), request.deviceTemplates);
        return success(scene);
    }

    @PreAuthorize("@ss.hasPermi('clock:scene:edit')")
    @PutMapping("/{sceneId}")
    public AjaxResult update(@PathVariable String sceneId, @RequestBody SceneRequest request)
    {
        Scene scene = sceneMapper.selectBySceneId(sceneId);
        if (scene == null)
        {
            return error(ErrorCode.getMessage(ErrorCode.NOT_FOUND));
        }
        if (request.sceneName != null)
        {
            scene.setSceneName(request.sceneName.trim());
        }
        if (request.templateId != null)
        {
            scene.setTemplateId(request.templateId);
        }
        if (request.remark != null)
        {
            scene.setRemark(request.remark);
        }
        scene.setUpdatedAt(new Date());
        sceneMapper.update(scene);
        if (request.deviceTemplates != null)
        {
            sceneMapper.deleteDevicesBySceneId(sceneId);
            saveDevices(sceneId, request.deviceTemplates);
        }
        return success(scene);
    }

    @PreAuthorize("@ss.hasPermi('clock:scene:remove')")
    @Log(title = "场景活动", businessType = BusinessType.DELETE)
    @DeleteMapping("/{sceneId}")
    public AjaxResult delete(@PathVariable String sceneId)
    {
        Scene scene = sceneMapper.selectBySceneId(sceneId);
        if (scene == null)
        {
            return error(ErrorCode.getMessage(ErrorCode.NOT_FOUND));
        }
        sceneMapper.deleteDevicesBySceneId(sceneId);
        sceneMapper.deleteBySceneId(sceneId);
        return success();
    }

    /** 应用场景：向全部启用设备批量下发模板（优先用该设备的覆盖映射，否则用场景默认模板），并记录应用前模板。 */
    @PreAuthorize("@ss.hasPermi('clock:scene:edit')")
    @Log(title = "场景活动", businessType = BusinessType.OTHER)
    @PostMapping("/{sceneId}/apply")
    public AjaxResult apply(@PathVariable String sceneId)
    {
        Scene scene = sceneMapper.selectBySceneId(sceneId);
        if (scene == null)
        {
            return error(ErrorCode.getMessage(ErrorCode.NOT_FOUND));
        }

        List<SceneDevice> mappings = sceneMapper.selectDevicesBySceneId(sceneId);
        Map<String, String> deviceTemplateMap = new HashMap<>();
        for (SceneDevice m : mappings)
        {
            deviceTemplateMap.put(m.getDeviceId(), m.getTemplateId());
        }

        List<Device> devices = deviceMapper.selectByStatus(1);
        for (Device d : devices)
        {
            deviceMapper.updatePrevTemplate(d.getDeviceId(), d.getCurrentTemplateId());
        }

        Date now = new Date();
        int sent = 0;
        for (Device d : devices)
        {
            String templateId = deviceTemplateMap.get(d.getDeviceId());
            if (templateId == null)
            {
                templateId = scene.getTemplateId();
            }
            if (templateId == null || templateId.isEmpty())
            {
                continue;
            }
            Command command = new Command();
            command.setCommandId("cmd-" + shortUuid());
            command.setDeviceId(d.getDeviceId());
            command.setAction(CommandAction.SWITCH_TEMPLATE);
            Map<String, Object> params = new HashMap<>();
            params.put("templateId", templateId);
            command.setParamsJson(JSON.toJSONString(params));
            command.setStatus(CommandStatus.PENDING);
            command.setTimeoutSeconds(30);
            command.setCreatedAt(now);
            commandMapper.insert(command);
            sent++;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("count", sent);
        data.put("templateId", scene.getTemplateId());
        return success(data);
    }

    /** 退出场景：把所有启用设备恢复到应用场景前的模板。 */
    @PreAuthorize("@ss.hasPermi('clock:scene:edit')")
    @Log(title = "场景活动", businessType = BusinessType.OTHER)
    @PostMapping("/exit")
    public AjaxResult exit()
    {
        List<Device> devices = deviceMapper.selectByStatusAndPrevNotNull(1);
        if (devices.isEmpty())
        {
            return error(ErrorCode.getMessage(ErrorCode.DEVICE_NOT_FOUND));
        }

        Date now = new Date();
        for (Device d : devices)
        {
            Command command = new Command();
            command.setCommandId("cmd-" + shortUuid());
            command.setDeviceId(d.getDeviceId());
            command.setAction(CommandAction.SWITCH_TEMPLATE);
            Map<String, Object> params = new HashMap<>();
            params.put("templateId", d.getPrevTemplateId());
            command.setParamsJson(JSON.toJSONString(params));
            command.setStatus(CommandStatus.PENDING);
            command.setTimeoutSeconds(30);
            command.setCreatedAt(now);
            commandMapper.insert(command);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("count", devices.size());
        return success(data);
    }

    private void saveDevices(String sceneId, List<DeviceTemplate> deviceTemplates)
    {
        if (deviceTemplates == null || deviceTemplates.isEmpty())
        {
            return;
        }
        for (DeviceTemplate dt : deviceTemplates)
        {
            if (dt.deviceId == null || dt.deviceId.isEmpty() || dt.templateId == null || dt.templateId.isEmpty())
            {
                continue;
            }
            SceneDevice sd = new SceneDevice();
            sd.setSceneId(sceneId);
            sd.setDeviceId(dt.deviceId);
            sd.setTemplateId(dt.templateId);
            sceneMapper.insertDevice(sd);
        }
    }

    private static String shortUuid()
    {
        String u = UUID.randomUUID().toString().replace("-", "");
        return u.substring(0, 12);
    }
}
