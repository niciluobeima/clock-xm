package com.ruoyi.clock.domain;

import java.util.Date;

/**
 * 固件版本。
 *
 * @author clockcenter
 */
public class Firmware
{
    private Long id;
    private String firmwareId;
    private String version;
    private String fileUrl;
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

    public String getFirmwareId()
    {
        return firmwareId;
    }

    public void setFirmwareId(String firmwareId)
    {
        this.firmwareId = firmwareId;
    }

    public String getVersion()
    {
        return version;
    }

    public void setVersion(String version)
    {
        this.version = version;
    }

    public String getFileUrl()
    {
        return fileUrl;
    }

    public void setFileUrl(String fileUrl)
    {
        this.fileUrl = fileUrl;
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
