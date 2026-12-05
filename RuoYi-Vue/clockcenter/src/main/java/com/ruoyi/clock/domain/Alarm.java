package com.ruoyi.clock.domain;

import java.util.Date;

/**
 * 告警。
 *
 * @author clockcenter
 */
public class Alarm
{
    private Long id;
    private String alarmId;
    private String deviceId;
    private String type = "custom"; // offline/timeout/custom
    private String level = "warn";  // info/warn/error
    private String message;
    private Integer status = 0;     // 0未处理 1已处理
    private Date createdAt;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getAlarmId()
    {
        return alarmId;
    }

    public void setAlarmId(String alarmId)
    {
        this.alarmId = alarmId;
    }

    public String getDeviceId()
    {
        return deviceId;
    }

    public void setDeviceId(String deviceId)
    {
        this.deviceId = deviceId;
    }

    public String getType()
    {
        return type;
    }

    public void setType(String type)
    {
        this.type = type;
    }

    public String getLevel()
    {
        return level;
    }

    public void setLevel(String level)
    {
        this.level = level;
    }

    public String getMessage()
    {
        return message;
    }

    public void setMessage(String message)
    {
        this.message = message;
    }

    public Integer getStatus()
    {
        return status;
    }

    public void setStatus(Integer status)
    {
        this.status = status;
    }

    public Date getCreatedAt()
    {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt)
    {
        this.createdAt = createdAt;
    }
}
