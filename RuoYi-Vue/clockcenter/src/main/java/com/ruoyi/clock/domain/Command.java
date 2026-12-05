package com.ruoyi.clock.domain;

import java.util.Date;

/**
 * 命令（含回执字段）。
 *
 * @author clockcenter
 */
public class Command
{
    private Long id;
    private String commandId;
    private String deviceId;
    private String action;
    private String paramsJson;
    private String status = "pending"; // pending/delivered/acked/timeout/failed
    private Integer errorCode;
    private String ackMessage;
    private Integer timeoutSeconds = 30;
    private Date createdAt;
    private Date deliveredAt;
    private Date ackedAt;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getCommandId()
    {
        return commandId;
    }

    public void setCommandId(String commandId)
    {
        this.commandId = commandId;
    }

    public String getDeviceId()
    {
        return deviceId;
    }

    public void setDeviceId(String deviceId)
    {
        this.deviceId = deviceId;
    }

    public String getAction()
    {
        return action;
    }

    public void setAction(String action)
    {
        this.action = action;
    }

    public String getParamsJson()
    {
        return paramsJson;
    }

    public void setParamsJson(String paramsJson)
    {
        this.paramsJson = paramsJson;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public Integer getErrorCode()
    {
        return errorCode;
    }

    public void setErrorCode(Integer errorCode)
    {
        this.errorCode = errorCode;
    }

    public String getAckMessage()
    {
        return ackMessage;
    }

    public void setAckMessage(String ackMessage)
    {
        this.ackMessage = ackMessage;
    }

    public Integer getTimeoutSeconds()
    {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(Integer timeoutSeconds)
    {
        this.timeoutSeconds = timeoutSeconds;
    }

    public Date getCreatedAt()
    {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt)
    {
        this.createdAt = createdAt;
    }

    public Date getDeliveredAt()
    {
        return deliveredAt;
    }

    public void setDeliveredAt(Date deliveredAt)
    {
        this.deliveredAt = deliveredAt;
    }

    public Date getAckedAt()
    {
        return ackedAt;
    }

    public void setAckedAt(Date ackedAt)
    {
        this.ackedAt = ackedAt;
    }
}
