package com.ruoyi.clock.domain.dto;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * ClockCenter 全部 DTO 聚合（公开静态嵌套类，等价 .NET 版 Models/Dto.cs）。
 * 字段名与前端 JSON 契约保持一致（camelCase）。
 *
 * @author clockcenter
 */
public final class ClockDto
{
    private ClockDto()
    {
    }

    // ============ 设备 ============
    public static class DeviceRegisterRequest
    {
        public String deviceName;
        public String deviceType = "LCD"; // LCD/LED/PTR/CUSTOM
        public String region = "SZ";
        public String remark;
    }

    public static class DeviceRegisterResponse
    {
        public String deviceId;
        public String deviceSecret; // 明文，仅此一次返回
        public String deviceName;
        public String deviceType;
        public String region;
    }

    public static class DeviceUpdateRequest
    {
        public String deviceName;
        public String remark;
        public Integer status;
    }

    public static class DeviceViewModel
    {
        public Long id;
        public String deviceId;
        public String deviceName;
        public String deviceType;
        public String region;
        public String groupId;      // 所属分组（null = 未分组）
        public String sensorId;     // 绑定的温湿度采集盒
        public String deviceSecret;
        public Boolean online;
        public String currentTemplateId;
        public Integer brightness;
        public String brightnessMode;
        public String displayMode;   // 当前显示状态 template/notice/countdown
        public String displayContent; // 当前显示内容
        public String powerState;
        public String scheduleSummary; // 定时开关机摘要（如"每天 07:00-21:00"）
        public Date lastHeartbeat;
        public Integer status;
        public String remark;
        public Date createdAt;
    }

    // ============ 模板 ============
    public static class TemplateRequest
    {
        public String templateName;
        public String layoutJson;
        public String remark;
    }

    public static class TemplateViewModel
    {
        public String templateId;
        public String templateName;
        public String layoutJson;
        public Integer version;
        public Integer status;
        public String remark;
        public Date createdAt;
    }

    // ============ 命令 ============
    public static class CommandRequest
    {
        public String deviceId;
        public String action;
        public Map<String, Object> params;
        public Integer timeoutSeconds = 30;
    }

    public static class CommandAckRequest
    {
        public String status = "acked"; // acked / failed
        public Integer errorCode = 0;
        public String message;
        public Integer brightness; // 设备回执的实际亮度（0-100，双向同步用）
    }

    public static class CommandViewModel
    {
        public String commandId;
        public String deviceId;
        public String action;
        public Map<String, Object> params;
        public String status;
        public Integer errorCode;
        public String ackMessage;
        public Integer timeoutSeconds;
        public Date createdAt;
        public Date deliveredAt;
        public Date ackedAt;
    }

    // ============ 节目单 ============
    public static class PlaylistRequest
    {
        public String name;
        public String deviceId;
        public Boolean enabled = true;
        public List<PlaylistItemRequest> items;
    }

    public static class PlaylistItemRequest
    {
        public String templateId;
        public Integer dayOfWeek;   // 1-7 周一至周日
        public String startTime;    // HH:mm
        public String endTime;      // HH:mm，可跨天
    }

    // ============ 仪表盘统计 ============
    public static class DashboardStats
    {
        public int deviceTotal;
        public int deviceOnline;
        public int deviceOffline;
        public int templateTotal;
        public int commandTotal;
        public int commandPending;
        public int alarmTotal;
        public int alarmUnhandled;
        public int sceneTotal;
        public int materialTotal;
        public int firmwareTotal;
    }

    // ============ 告警 ============
    public static class AlarmRequest
    {
        public String deviceId;
        public String type = "custom"; // offline/timeout/custom
        public String level = "warn";  // info/warn/error
        public String message;
    }

    // ============ 场景 ============
    public static class SceneRequest
    {
        public String sceneName;
        public String templateId; // 默认模板（未单独指定的设备使用）
        public String remark;
        public List<DeviceTemplate> deviceTemplates; // 设备覆盖映射
    }

    public static class DeviceTemplate
    {
        public String deviceId;
        public String templateId;
    }

    // ============ 素材 ============
    public static class MaterialRequest
    {
        public String name;
        public String type = "image"; // image/video/text
        public String url;
        public String remark;
    }

    // ============ 固件 ============
    public static class FirmwareRequest
    {
        public String version;
        public String fileUrl;
        public String remark;
    }

    public static class UpgradeTaskRequest
    {
        public String firmwareId;
        public String deviceId;
    }

    // ============ 广播 ============
    public static class BroadcastRequest
    {
        public List<String> deviceIds; // 为空 = 全部设备
        public String content;
        public String targetTime; // 倒计时目标时间
        public String title;      // 倒计时标题
        public Integer fontSize;      // 广播内容字号(px)，null 或 <=0 时用默认 48
        public Integer titleFontSize; // 倒计时标题字号(px)，null 或 <=0 时用默认 20
    }

    // ============ 授时 ============
    public static class TimeSyncConfig
    {
        public String source = "ntp";      // ntp/gps/beidou
        public String ntpServer = "ntp.aliyun.com";
        public int syncIntervalSeconds = 300;
    }

    // ============ 定时开关机 ============
    public static class PowerScheduleItem
    {
        public int dayOfWeek;       // 1=周一 ... 7=周日
        public String powerOnTime;  // HH:mm，空=不自动开机
        public String powerOffTime; // HH:mm，空=不自动关机
    }

    public static class PowerScheduleRequest
    {
        public List<PowerScheduleItem> schedules; // 一周 7 天设置，整体保存
    }
}
