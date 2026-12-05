package com.ruoyi.clock.controller;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruoyi.clock.common.ErrorCode;
import com.ruoyi.clock.domain.ClockTemplate;
import com.ruoyi.clock.domain.Device;
import com.ruoyi.clock.domain.PowerSchedule;
import com.ruoyi.clock.domain.dto.ClockDto.DeviceRegisterRequest;
import com.ruoyi.clock.domain.dto.ClockDto.DeviceRegisterResponse;
import com.ruoyi.clock.domain.dto.ClockDto.DeviceUpdateRequest;
import com.ruoyi.clock.domain.dto.ClockDto.DeviceViewModel;
import com.ruoyi.clock.mapper.PowerScheduleMapper;
import com.ruoyi.clock.service.DeviceService;
import com.ruoyi.clock.service.TemplateService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;

/**
 * 设备接口。
 *
 * @author clockcenter
 */
@RestController
@RequestMapping("/clock/device")
public class DeviceController extends ClockBaseController
{
    private final DeviceService deviceService;

    private final TemplateService templateService;

    private final PowerScheduleMapper powerScheduleMapper;

    private final String uploadDir;

    public DeviceController(DeviceService deviceService, TemplateService templateService,
            PowerScheduleMapper powerScheduleMapper,
            @Value("${clock.upload-dir:}") String uploadDir)
    {
        this.deviceService = deviceService;
        this.templateService = templateService;
        this.powerScheduleMapper = powerScheduleMapper;
        this.uploadDir = uploadDir;
    }

    /** 注册设备（管理端）。返回的 DeviceSecret 仅此一次。 */
    @PreAuthorize("@ss.hasPermi('clock:device:add')")
    @Log(title = "设备管理", businessType = BusinessType.INSERT)
    @PostMapping("/register")
    public AjaxResult register(@RequestBody DeviceRegisterRequest request)
    {
        DeviceService.RegisterResult r = deviceService.register(request);
        if (r.code == ErrorCode.OK)
        {
            return success(r.data);
        }
        return error(ErrorCode.getMessage(r.code));
    }

    /** 设备列表（管理端）。 */
    @PreAuthorize("@ss.hasPermi('clock:device:list')")
    @GetMapping("/list")
    public AjaxResult list(@RequestParam(required = false) String type,
            @RequestParam(required = false) String region,
            @RequestParam(required = false) Boolean online)
    {
        List<Device> devices = deviceService.list(type, region, online);
        List<DeviceViewModel> view = new ArrayList<>();
        for (Device d : devices)
        {
            view.add(toView(d));
        }
        return success(view);
    }

    /** 设备详情（管理端）。 */
    @PreAuthorize("@ss.hasPermi('clock:device:query')")
    @GetMapping("/{deviceId}")
    public AjaxResult get(@PathVariable String deviceId)
    {
        Device device = deviceService.get(deviceId);
        return device == null ? error(ErrorCode.getMessage(ErrorCode.DEVICE_NOT_FOUND)) : success(toView(device));
    }

    /** 更新设备（管理端）。 */
    @PreAuthorize("@ss.hasPermi('clock:device:edit')")
    @PutMapping("/{deviceId}")
    public AjaxResult update(@PathVariable String deviceId, @RequestBody DeviceUpdateRequest request)
    {
        DeviceService.UpdateResult r = deviceService.update(deviceId, request);
        return r.code == ErrorCode.OK ? success(toView(r.data)) : error(ErrorCode.getMessage(r.code));
    }

    /** 设备心跳上报（设备直连，用 Header X-Device-Secret 鉴权，不走若依 JWT）。可选 body 带 brightness 上报实际亮度。 */
    @PostMapping("/{deviceId}/heartbeat")
    public AjaxResult heartbeat(@PathVariable String deviceId,
            @RequestHeader(value = "X-Device-Secret", required = false) String secret,
            @RequestBody(required = false) Map<String, Object> body)
    {
        int code = deviceService.verifySecret(deviceId, secret);
        if (code != ErrorCode.OK)
        {
            return error(ErrorCode.getMessage(code));
        }
        Integer brightness = null;
        if (body != null && body.get("brightness") instanceof Number)
        {
            brightness = ((Number) body.get("brightness")).intValue();
        }
        String displayMode = body == null ? null : (String) body.get("displayMode");
        String displayContent = body == null ? null : (String) body.get("displayContent");
        deviceService.heartbeat(deviceId, brightness, displayMode, displayContent);
        return success();
    }

    /** 设备截图上报（设备直连，Header X-Device-Secret 鉴权）。body: {image: <base64>}，存盘返回 URL。 */
    @PostMapping("/{deviceId}/screenshot")
    public AjaxResult screenshot(@PathVariable String deviceId,
            @RequestHeader(value = "X-Device-Secret", required = false) String secret,
            @RequestBody(required = false) Map<String, Object> body)
    {
        int code = deviceService.verifySecret(deviceId, secret);
        if (code != ErrorCode.OK)
        {
            return error(ErrorCode.getMessage(code));
        }
        if (body == null || !(body.get("image") instanceof String))
        {
            return error(ErrorCode.getMessage(ErrorCode.BAD_REQUEST));
        }
        String image = (String) body.get("image");
        if (image.isEmpty())
        {
            return error(ErrorCode.getMessage(ErrorCode.BAD_REQUEST));
        }
        try
        {
            // 去掉可能的 data:image/...;base64, 前缀
            String base64 = image;
            int comma = base64.indexOf(',');
            if (comma >= 0 && base64.startsWith("data:"))
            {
                base64 = base64.substring(comma + 1);
            }
            byte[] bytes = Base64.getDecoder().decode(base64);

            String baseDir = isBlank(uploadDir)
                    ? new File(System.getProperty("java.io.tmpdir"), "clockcenter/uploads").getAbsolutePath()
                    : uploadDir;
            File dir = new File(baseDir, "screenshots");
            if (!dir.exists())
            {
                dir.mkdirs();
            }
            String fileName = deviceId + "_" + System.currentTimeMillis() + ".png";
            File target = new File(dir, fileName);
            try (FileOutputStream fos = new FileOutputStream(target))
            {
                fos.write(bytes);
            }
            Map<String, Object> data = new HashMap<>();
            data.put("url", "/uploads/screenshots/" + fileName);
            return success(data);
        }
        catch (Exception e)
        {
            return error(ErrorCode.getMessage(ErrorCode.INTERNAL_ERROR));
        }
    }

    /** 设备拉取自己当前应显示的模板（设备直连，刷新/重启后恢复显示用）。 */
    @GetMapping("/{deviceId}/current-template")
    public AjaxResult currentTemplate(@PathVariable String deviceId,
            @RequestHeader(value = "X-Device-Secret", required = false) String secret)
    {
        int code = deviceService.verifySecret(deviceId, secret);
        if (code != ErrorCode.OK)
        {
            return error(ErrorCode.getMessage(code));
        }
        Map<String, Object> data = new HashMap<>();
        data.put("templateId", null);
        data.put("layoutJson", null);
        Device device = deviceService.get(deviceId);
        if (device != null && device.getCurrentTemplateId() != null)
        {
            ClockTemplate tpl = templateService.get(device.getCurrentTemplateId());
            if (tpl != null)
            {
                data.put("templateId", tpl.getTemplateId());
                data.put("layoutJson", tpl.getLayoutJson());
            }
        }
        return success(data);
    }

    /** 删除设备（管理端）。 */
    @PreAuthorize("@ss.hasPermi('clock:device:remove')")
    @Log(title = "设备管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{deviceId}")
    public AjaxResult delete(@PathVariable String deviceId)
    {
        int code = deviceService.delete(deviceId);
        if (code == ErrorCode.OK)
        {
            return success();
        }
        return error(ErrorCode.getMessage(code));
    }

    /** 重置设备密钥（管理端）。返回新密钥仅此一次。 */
    @PreAuthorize("@ss.hasPermi('clock:device:edit')")
    @Log(title = "设备管理", businessType = BusinessType.UPDATE)
    @PutMapping("/{deviceId}/reset-secret")
    public AjaxResult resetSecret(@PathVariable String deviceId)
    {
        DeviceService.ResetResult r = deviceService.resetSecret(deviceId);
        if (r.code == ErrorCode.OK)
        {
            Map<String, Object> data = new HashMap<>();
            data.put("deviceId", deviceId);
            data.put("deviceSecret", r.secret);
            return success(data);
        }
        return error(ErrorCode.getMessage(r.code));
    }

    private DeviceViewModel toView(Device d)
    {
        DeviceViewModel v = new DeviceViewModel();
        v.id = d.getId();
        v.deviceId = d.getDeviceId();
        v.deviceName = d.getDeviceName();
        v.deviceType = d.getDeviceType();
        v.region = d.getRegion();
        v.groupId = d.getGroupId();
        v.sensorId = d.getSensorId();
        v.deviceSecret = d.getDeviceSecretPlain();
        v.online = d.getOnline();
        v.currentTemplateId = d.getCurrentTemplateId();
        v.brightness = d.getBrightness();
        v.brightnessMode = d.getBrightnessMode();
        v.displayMode = d.getDisplayMode();
        v.displayContent = d.getDisplayContent();
        v.powerState = d.getPowerState();
        v.scheduleSummary = buildScheduleSummary(d.getDeviceId());
        v.lastHeartbeat = d.getLastHeartbeat();
        v.status = d.getStatus();
        v.remark = d.getRemark();
        v.createdAt = d.getCreatedAt();
        return v;
    }

    /** 生成设备定时开关机摘要：每天 / 周一至周五 / 已设置 N 天 / 未设置。 */
    private String buildScheduleSummary(String deviceId)
    {
        List<PowerSchedule> list = powerScheduleMapper.selectByDeviceId(deviceId);
        if (list == null || list.isEmpty())
        {
            return "未设置";
        }
        String[] onArr = new String[8];
        String[] offArr = new String[8];
        boolean any = false;
        for (PowerSchedule s : list)
        {
            int d = s.getDayOfWeek() == null ? 0 : s.getDayOfWeek();
            if (d >= 1 && d <= 7)
            {
                onArr[d] = s.getPowerOnTime();
                offArr[d] = s.getPowerOffTime();
                if (onArr[d] != null || offArr[d] != null)
                {
                    any = true;
                }
            }
        }
        if (!any)
        {
            return "未设置";
        }
        // 7 天完全一致
        boolean allSame = true;
        for (int i = 2; i <= 7; i++)
        {
            if (!eq(onArr[i], onArr[1]) || !eq(offArr[i], offArr[1]))
            {
                allSame = false;
                break;
            }
        }
        if (allSame)
        {
            return fmt("每天", onArr[1], offArr[1]);
        }
        // 周一至周五一致且周末为空
        boolean weekdaySame = true;
        for (int i = 2; i <= 5; i++)
        {
            if (!eq(onArr[i], onArr[1]) || !eq(offArr[i], offArr[1]))
            {
                weekdaySame = false;
                break;
            }
        }
        boolean weekendEmpty = onArr[6] == null && offArr[6] == null && onArr[7] == null && offArr[7] == null;
        if (weekdaySame && weekendEmpty)
        {
            return fmt("周一至周五", onArr[1], offArr[1]);
        }
        // 其他：统计设置天数
        int days = 0;
        for (int i = 1; i <= 7; i++)
        {
            if (onArr[i] != null || offArr[i] != null)
            {
                days++;
            }
        }
        return "已设置 " + days + " 天";
    }

    private static String fmt(String prefix, String on, String off)
    {
        if (on != null && off != null)
        {
            return prefix + " " + on + "-" + off;
        }
        if (on != null)
        {
            return prefix + " " + on + " 开机";
        }
        if (off != null)
        {
            return prefix + " " + off + " 休眠";
        }
        return "未设置";
    }

    private static boolean eq(String a, String b)
    {
        return (a == null && b == null) || (a != null && a.equals(b));
    }

    private static boolean isBlank(String s)
    {
        return s == null || s.trim().isEmpty();
    }
}
