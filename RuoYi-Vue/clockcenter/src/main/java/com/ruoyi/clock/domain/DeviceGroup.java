package com.ruoyi.clock.domain;

import java.util.Date;

/**
 * 设备分组（自由命名：学校按年级、医院按科室、商场按楼层等，含义由使用者决定）。
 *
 * @author clockcenter
 */
public class DeviceGroup
{
    private Long id;
    private String groupId;
    private String groupName;
    private String remark;
    private Date createdAt;

    /** 统计字段（非表列）：组内设备数 */
    private Integer deviceCount;
    /** 统计字段（非表列）：组内在线设备数 */
    private Integer onlineCount;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getGroupId()
    {
        return groupId;
    }

    public void setGroupId(String groupId)
    {
        this.groupId = groupId;
    }

    public String getGroupName()
    {
        return groupName;
    }

    public void setGroupName(String groupName)
    {
        this.groupName = groupName;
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

    public Integer getDeviceCount()
    {
        return deviceCount;
    }

    public void setDeviceCount(Integer deviceCount)
    {
        this.deviceCount = deviceCount;
    }

    public Integer getOnlineCount()
    {
        return onlineCount;
    }

    public void setOnlineCount(Integer onlineCount)
    {
        this.onlineCount = onlineCount;
    }
}
