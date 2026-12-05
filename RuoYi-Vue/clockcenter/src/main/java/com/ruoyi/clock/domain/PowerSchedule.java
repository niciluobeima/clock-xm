package com.ruoyi.clock.domain;

import java.util.Date;

/**
 * 设备定时开关机（按星期几，每天可单独设置开机/关机时间）。
 *
 * @author clockcenter
 */
public class PowerSchedule
{
    private Long id;
    private String deviceId;
    private Integer dayOfWeek; // 1=周一 ... 7=周日
    private String powerOnTime; // HH:mm，空=不自动开机
    private String powerOffTime; // HH:mm，空=不自动关机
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

    public Integer getDayOfWeek()
    {
        return dayOfWeek;
    }

    public void setDayOfWeek(Integer dayOfWeek)
    {
        this.dayOfWeek = dayOfWeek;
    }

    public String getPowerOnTime()
    {
        return powerOnTime;
    }

    public void setPowerOnTime(String powerOnTime)
    {
        this.powerOnTime = powerOnTime;
    }

    public String getPowerOffTime()
    {
        return powerOffTime;
    }

    public void setPowerOffTime(String powerOffTime)
    {
        this.powerOffTime = powerOffTime;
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
