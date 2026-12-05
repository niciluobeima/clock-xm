package com.ruoyi.clock.domain;

import java.util.Date;

import com.ruoyi.clock.common.CommandStatus;

/**
 * 固件升级任务。
 *
 * @author clockcenter
 */
public class UpgradeTask
{
    private Long id;
    private String taskId;
    private String firmwareId;
    private String deviceId;
    private String status = CommandStatus.PENDING;
    private Date createdAt;
    private Date finishedAt;
    private String message;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getTaskId()
    {
        return taskId;
    }

    public void setTaskId(String taskId)
    {
        this.taskId = taskId;
    }

    public String getFirmwareId()
    {
        return firmwareId;
    }

    public void setFirmwareId(String firmwareId)
    {
        this.firmwareId = firmwareId;
    }

    public String getDeviceId()
    {
        return deviceId;
    }

    public void setDeviceId(String deviceId)
    {
        this.deviceId = deviceId;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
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

    public Date getFinishedAt()
    {
        return finishedAt;
    }

    public void setFinishedAt(Date finishedAt)
    {
        this.finishedAt = finishedAt;
    }

    public String getMessage()
    {
        return message;
    }

    public void setMessage(String message)
    {
        this.message = message;
    }
}
