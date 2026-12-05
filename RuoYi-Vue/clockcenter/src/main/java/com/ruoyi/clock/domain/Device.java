package com.ruoyi.clock.domain;

import java.util.Date;

/**
 * 设备。
 *
 * @author clockcenter
 */
public class Device
{
    private Long id;
    private String deviceId;
    private String deviceName;
    private String deviceType;   // LCD / LED / PTR / CUSTOM
    private String region;
    private String groupId;          // 所属分组（可空 = 未分组）
    private String sensorId;         // 绑定的温湿度采集盒
    private String deviceSecret; // SHA256 哈希
    private String deviceSecretPlain; // 明文密钥（设备列表展示用）
    private Boolean online = false;
    private String currentTemplateId;
    private String prevTemplateId; // 场景应用前的模板（退出场景恢复用）
    private Integer brightness;      // 亮度 0-100
    private String brightnessMode;   // 亮度模式 auto/manual
    private String displayMode;      // 当前显示状态 template/notice/countdown（心跳上报）
    private String displayContent;   // 当前显示内容（广播内容 / 倒计时目标）
    private String powerState;       // 电源状态 on/off/rebooting
    private Date lastHeartbeat;
    private Integer status = 1;
    private String remark;
    private Date createdAt;
    private Date updatedAt;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getDeviceId()
    {
        return deviceId;
    }

    public void setDeviceId(String deviceId)
    {
        this.deviceId = deviceId;
    }

    public String getDeviceName()
    {
        return deviceName;
    }

    public void setDeviceName(String deviceName)
    {
        this.deviceName = deviceName;
    }

    public String getDeviceType()
    {
        return deviceType;
    }

    public void setDeviceType(String deviceType)
    {
        this.deviceType = deviceType;
    }

    public String getRegion()
    {
        return region;
    }

    public void setRegion(String region)
    {
        this.region = region;
    }

    public String getGroupId()
    {
        return groupId;
    }

    public void setGroupId(String groupId)
    {
        this.groupId = groupId;
    }

    public String getSensorId()
    {
        return sensorId;
    }

    public void setSensorId(String sensorId)
    {
        this.sensorId = sensorId;
    }

    public String getDeviceSecret()
    {
        return deviceSecret;
    }

    public void setDeviceSecret(String deviceSecret)
    {
        this.deviceSecret = deviceSecret;
    }

    public String getDeviceSecretPlain()
    {
        return deviceSecretPlain;
    }

    public void setDeviceSecretPlain(String deviceSecretPlain)
    {
        this.deviceSecretPlain = deviceSecretPlain;
    }

    public Boolean getOnline()
    {
        return online;
    }

    public void setOnline(Boolean online)
    {
        this.online = online;
    }

    public String getCurrentTemplateId()
    {
        return currentTemplateId;
    }

    public void setCurrentTemplateId(String currentTemplateId)
    {
        this.currentTemplateId = currentTemplateId;
    }

    public String getPrevTemplateId()
    {
        return prevTemplateId;
    }

    public void setPrevTemplateId(String prevTemplateId)
    {
        this.prevTemplateId = prevTemplateId;
    }

    public Integer getBrightness()
    {
        return brightness;
    }

    public void setBrightness(Integer brightness)
    {
        this.brightness = brightness;
    }

    public String getBrightnessMode()
    {
        return brightnessMode;
    }

    public void setBrightnessMode(String brightnessMode)
    {
        this.brightnessMode = brightnessMode;
    }

    public String getDisplayMode()
    {
        return displayMode;
    }

    public void setDisplayMode(String displayMode)
    {
        this.displayMode = displayMode;
    }

    public String getDisplayContent()
    {
        return displayContent;
    }

    public void setDisplayContent(String displayContent)
    {
        this.displayContent = displayContent;
    }

    public String getPowerState()
    {
        return powerState;
    }

    public void setPowerState(String powerState)
    {
        this.powerState = powerState;
    }

    public Date getLastHeartbeat()
    {
        return lastHeartbeat;
    }

    public void setLastHeartbeat(Date lastHeartbeat)
    {
        this.lastHeartbeat = lastHeartbeat;
    }

    public Integer getStatus()
    {
        return status;
    }

    public void setStatus(Integer status)
    {
        this.status = status;
    }

    public String getRemark()
    {
        return remark;
    }

    public void setRemark(String remark)
    {
        this.remark = remark;
    }

    public Date getCreatedAt()
    {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt)
    {
        this.createdAt = createdAt;
    }

    public Date getUpdatedAt()
    {
        return updatedAt;
    }

    public void setUpdatedAt(Date updatedAt)
    {
        this.updatedAt = updatedAt;
    }
}
