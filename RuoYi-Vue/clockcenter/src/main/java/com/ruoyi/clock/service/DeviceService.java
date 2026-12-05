package com.ruoyi.clock.service;

import java.util.Date;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.ruoyi.clock.common.DeviceIdGenerator;
import com.ruoyi.clock.common.ErrorCode;
import com.ruoyi.clock.common.SecretHasher;
import com.ruoyi.clock.domain.Alarm;
import com.ruoyi.clock.domain.Device;
import com.ruoyi.clock.domain.dto.ClockDto.DeviceRegisterRequest;
import com.ruoyi.clock.domain.dto.ClockDto.DeviceRegisterResponse;
import com.ruoyi.clock.domain.dto.ClockDto.DeviceUpdateRequest;
import com.ruoyi.clock.mapper.AlarmMapper;
import com.ruoyi.clock.mapper.DeviceMapper;

/**
 * 设备服务。
 *
 * @author clockcenter
 */
@Service
public class DeviceService
{
    private final DeviceMapper deviceMapper;

    private final AlarmMapper alarmMapper;

    private final String idPrefix;

    private final int offlineThresholdSeconds;

    private final boolean authEnabled;

    public DeviceService(DeviceMapper deviceMapper, AlarmMapper alarmMapper,
            @Value("${clock.device.id-prefix:CLK}") String idPrefix,
            @Value("${clock.device.offline-threshold-seconds:30}") int offlineThresholdSeconds,
            @Value("${clock.device.auth-enabled:true}") boolean authEnabled)
    {
        this.deviceMapper = deviceMapper;
        this.alarmMapper = alarmMapper;
        this.idPrefix = idPrefix;
        this.offlineThresholdSeconds = offlineThresholdSeconds;
        this.authEnabled = authEnabled;
    }

    /** 注册设备：生成 DeviceId + DeviceSecret（明文仅返回一次）。 */
    public RegisterResult register(DeviceRegisterRequest request)
    {
        RegisterResult result = new RegisterResult();
        String type = normalize(request.deviceType);
        String region = normalize(request.region);
        String name = request.deviceName == null ? null : request.deviceName.trim();

        if (isBlank(name) || isBlank(type) || isBlank(region))
        {
            result.code = ErrorCode.BAD_REQUEST;
            return result;
        }

        String prefix = isBlank(idPrefix) ? DeviceIdGenerator.DEFAULT_PREFIX : idPrefix;
        List<String> existing = deviceMapper.selectIdsByPrefix(prefix + "-" + region + "-" + type + "-");
        int seq = DeviceIdGenerator.nextSequence(existing, prefix, region, type);
        String deviceId = DeviceIdGenerator.build(prefix, region, type, seq);
        String secret = SecretHasher.generateSecret();

        Device device = new Device();
        device.setDeviceId(deviceId);
        device.setDeviceName(name);
        device.setDeviceType(type);
        device.setRegion(region);
        device.setDeviceSecret(SecretHasher.hash(secret));
        device.setDeviceSecretPlain(secret);
        device.setOnline(false);
        device.setStatus(1);
        device.setRemark(request.remark);
        device.setCreatedAt(new Date());
        device.setUpdatedAt(new Date());
        deviceMapper.insert(device);

        DeviceRegisterResponse data = new DeviceRegisterResponse();
        data.deviceId = deviceId;
        data.deviceSecret = secret;
        data.deviceName = name;
        data.deviceType = type;
        data.region = region;
        result.data = data;
        result.code = ErrorCode.OK;
        return result;
    }

    public Device get(String deviceId)
    {
        return deviceMapper.selectByDeviceId(deviceId);
    }

    public List<Device> list(String type, String region, Boolean online)
    {
        return deviceMapper.selectList(isBlank(type) ? null : normalize(type),
                isBlank(region) ? null : normalize(region), online);
    }

    /** 更新设备。返回错误码（0 成功，data 为更新后的设备）。 */
    public UpdateResult update(String deviceId, DeviceUpdateRequest request)
    {
        UpdateResult result = new UpdateResult();
        Device device = deviceMapper.selectByDeviceId(deviceId);
        if (device == null)
        {
            result.code = ErrorCode.DEVICE_NOT_FOUND;
            return result;
        }
        if (request.deviceName != null)
        {
            device.setDeviceName(request.deviceName.trim());
        }
        if (request.remark != null)
        {
            device.setRemark(request.remark);
        }
        if (request.status != null)
        {
            device.setStatus(request.status);
        }
        device.setUpdatedAt(new Date());
        deviceMapper.update(device);

        result.data = deviceMapper.selectByDeviceId(deviceId);
        result.code = ErrorCode.OK;
        return result;
    }

    /** 心跳：置在线并刷新时间。 */
    public int heartbeat(String deviceId)
    {
        return heartbeat(deviceId, null, null, null);
    }

    /** 心跳（带亮度上报）：置在线 + 可选更新亮度（双向同步，保持原亮度模式）。 */
    public int heartbeat(String deviceId, Integer brightness)
    {
        return heartbeat(deviceId, brightness, null, null);
    }

    /** 心跳（带亮度 + 显示状态上报）：置在线 + 亮度 + 当前显示状态（广播/倒计时/模板）。 */
    public int heartbeat(String deviceId, Integer brightness, String displayMode, String displayContent)
    {
        Device device = deviceMapper.selectByDeviceId(deviceId);
        if (device == null)
        {
            return ErrorCode.DEVICE_NOT_FOUND;
        }
        if (device.getStatus() == null || device.getStatus() != 1)
        {
            return ErrorCode.CREDENTIAL_DISABLED;
        }
        deviceMapper.updateHeartbeat(deviceId, new Date(),
                isBlank(displayMode) ? null : displayMode,
                displayContent == null ? null : displayContent.length() > 500 ? displayContent.substring(0, 500) : displayContent);
        // 重启中的设备重新心跳 → 说明重启完成，恢复电源状态为 on
        if ("rebooting".equals(device.getPowerState()))
        {
            deviceMapper.updatePowerState(deviceId, "on", new Date());
        }
        // 亮度上报（设备实际背光值，覆盖"重启后亮度漂移"等场景）
        if (brightness != null)
        {
            int v = Math.max(0, Math.min(100, brightness));
            String mode = device.getBrightnessMode();
            deviceMapper.updateBrightness(deviceId, v, isBlank(mode) ? "manual" : mode, new Date());
        }
        return ErrorCode.OK;
    }

    /** 校验设备密钥（用于设备直连上报）。authEnabled=false 时跳过密钥校验。 */
    public int verifySecret(String deviceId, String secret)
    {
        Device device = deviceMapper.selectByDeviceId(deviceId);
        if (device == null)
        {
            return ErrorCode.DEVICE_NOT_FOUND;
        }
        if (device.getStatus() == null || device.getStatus() != 1)
        {
            return ErrorCode.CREDENTIAL_DISABLED;
        }
        if (authEnabled && !SecretHasher.verify(secret, device.getDeviceSecret()))
        {
            return ErrorCode.DEVICE_SECRET_INVALID;
        }
        return ErrorCode.OK;
    }

    /** 删除设备。 */
    public int delete(String deviceId)
    {
        Device device = deviceMapper.selectByDeviceId(deviceId);
        if (device == null)
        {
            return ErrorCode.DEVICE_NOT_FOUND;
        }
        deviceMapper.deleteByDeviceId(deviceId);
        return ErrorCode.OK;
    }

    /** 重置设备密钥：保留 DeviceId，重新生成 DeviceSecret（明文仅返回一次）。 */
    public ResetResult resetSecret(String deviceId)
    {
        ResetResult result = new ResetResult();
        Device device = deviceMapper.selectByDeviceId(deviceId);
        if (device == null)
        {
            result.code = ErrorCode.DEVICE_NOT_FOUND;
            return result;
        }
        String secret = SecretHasher.generateSecret();
        deviceMapper.updateSecret(deviceId, SecretHasher.hash(secret), secret, new Date());
        result.secret = secret;
        result.code = ErrorCode.OK;
        return result;
    }

    /** 扫描心跳超时的设备，置为离线并生成离线告警。返回被置离线的设备数。 */
    public int expireOffline()
    {
        int threshold = offlineThresholdSeconds > 0 ? offlineThresholdSeconds : 30;
        Date cutoff = new Date(System.currentTimeMillis() - threshold * 1000L);

        List<Device> devices = deviceMapper.selectOnlineExpired(cutoff);
        if (devices.isEmpty())
        {
            return 0;
        }

        Date now = new Date();
        for (Device d : devices)
        {
            deviceMapper.updateOnline(d.getDeviceId(), false, now);
            Alarm alarm = new Alarm();
            alarm.setAlarmId("alarm-" + shortUuid());
            alarm.setDeviceId(d.getDeviceId());
            alarm.setType("offline");
            alarm.setLevel("warn");
            alarm.setMessage("设备「" + d.getDeviceName() + "」心跳超时，已自动标记为离线");
            alarm.setStatus(0);
            alarm.setCreatedAt(now);
            alarmMapper.insert(alarm);
        }
        return devices.size();
    }

    private static String normalize(String s)
    {
        if (s == null)
        {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (char c : s.trim().toUpperCase().toCharArray())
        {
            if (Character.isLetterOrDigit(c))
            {
                sb.append(c);
            }
        }
        return sb.toString();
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

    // ---- 结果载体 ----

    public static class RegisterResult
    {
        public DeviceRegisterResponse data;
        public int code;
    }

    public static class UpdateResult
    {
        public Device data;
        public int code;
    }

    public static class ResetResult
    {
        public String secret;
        public int code;
    }
}
