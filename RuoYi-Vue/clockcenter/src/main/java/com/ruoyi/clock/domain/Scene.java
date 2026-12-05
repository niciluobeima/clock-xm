package com.ruoyi.clock.domain;

import java.util.Date;
import java.util.List;

/**
 * 场景（场景活动：一键切换整套显示策略）。
 *
 * @author clockcenter
 */
public class Scene
{
    private Long id;
    private String sceneId;
    private String sceneName;
    private String templateId; // 场景默认模板
    private Integer status = 1;
    private String remark;
    private Date createdAt;
    private Date updatedAt;

    private List<SceneDevice> devices; // 场景内设备模板映射（非表字段，仅用于展示）

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getSceneId()
    {
        return sceneId;
    }

    public void setSceneId(String sceneId)
    {
        this.sceneId = sceneId;
    }

    public String getSceneName()
    {
        return sceneName;
    }

    public void setSceneName(String sceneName)
    {
        this.sceneName = sceneName;
    }

    public String getTemplateId()
    {
        return templateId;
    }

    public void setTemplateId(String templateId)
    {
        this.templateId = templateId;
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

    public List<SceneDevice> getDevices()
    {
        return devices;
    }

    public void setDevices(List<SceneDevice> devices)
    {
        this.devices = devices;
    }
}
