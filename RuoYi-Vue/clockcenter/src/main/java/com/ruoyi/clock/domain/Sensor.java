package com.ruoyi.clock.domain;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 温湿度采集盒：独立硬件采集温湿度后上报平台，数据库保存最新值与历史数据。
 * 屏（设备）绑定采集盒后，模板"温湿度"组件轮询平台接口显示。
 *
 * @author clockcenter
 */
public class Sensor
{
    private Long id;
    private String sensorId;
    private String sensorName;
    private String sensorSecret;
    private BigDecimal temp;
    private BigDecimal humidity;
    private Date lastReportTime;
    private Integer status;
    private String remark;
    private Date createdAt;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getSensorId()
    {
        return sensorId;
    }

    public void setSensorId(String sensorId)
    {
        this.sensorId = sensorId;
    }

    public String getSensorName()
    {
        return sensorName;
    }

    public void setSensorName(String sensorName)
    {
        this.sensorName = sensorName;
    }

    public String getSensorSecret()
    {
        return sensorSecret;
    }

    public void setSensorSecret(String sensorSecret)
    {
        this.sensorSecret = sensorSecret;
    }

    public BigDecimal getTemp()
    {
        return temp;
    }

    public void setTemp(BigDecimal temp)
    {
        this.temp = temp;
    }

    public BigDecimal getHumidity()
    {
        return humidity;
    }

    public void setHumidity(BigDecimal humidity)
    {
        this.humidity = humidity;
    }

    public Date getLastReportTime()
    {
        return lastReportTime;
    }

    public void setLastReportTime(Date lastReportTime)
    {
        this.lastReportTime = lastReportTime;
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
}
