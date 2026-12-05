package com.ruoyi.clock.common;

/**
 * MQTT Topic 命名规范（固化在代码中，供后续接入 MQTT 客户端/服务端复用）。
 * 约定：
 *   - Topic 根：clock（可在配置 clock.mqtt.topic-root 覆盖）
 *   - 层次：{root}/{deviceId}/{channel}[/{sub}]
 *   - 上行（设备 → 平台）：attribute / status / heartbeat / command/ack
 *   - 下行（平台 → 设备）：command / config
 *   - 通配订阅：{root}/+/status 订阅所有设备状态
 *
 * @author clockcenter
 */
public final class MqttSpec
{
    public static final String DEFAULT_TOPIC_ROOT = "clock";

    private MqttSpec()
    {
    }

    // ---- 上行（设备 → 平台）----
    public static String attribute(String root, String deviceId)
    {
        return root + "/" + deviceId + "/attribute";
    }

    public static String status(String root, String deviceId)
    {
        return root + "/" + deviceId + "/status";
    }

    public static String heartbeat(String root, String deviceId)
    {
        return root + "/" + deviceId + "/heartbeat";
    }

    public static String commandAck(String root, String deviceId)
    {
        return root + "/" + deviceId + "/command/ack";
    }

    // ---- 下行（平台 → 设备）----
    public static String command(String root, String deviceId)
    {
        return root + "/" + deviceId + "/command";
    }

    public static String config(String root, String deviceId)
    {
        return root + "/" + deviceId + "/config";
    }

    // ---- 遗嘱 ----
    public static String will(String root, String deviceId)
    {
        return root + "/" + deviceId + "/will";
    }

    // ---- 通配订阅 ----
    public static String allStatus(String root)
    {
        return root + "/+/status";
    }

    public static String allAttribute(String root)
    {
        return root + "/+/attribute";
    }

    public static String allCommandAck(String root)
    {
        return root + "/+/command/ack";
    }
}
