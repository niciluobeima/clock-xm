package com.ruoyi.clock.domain;

import java.util.Date;

/**
 * 节目单（轮播计划）：绑定一台设备，按星期+时间段自动切换模板。
 *
 * @author clockcenter
 */
public class Playlist
{
    private Long id;
    private String playlistId;
    private String name;
    private String deviceId;
    private Integer enabled;
    private String lastTemplateId;
    private Date createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPlaylistId() { return playlistId; }
    public void setPlaylistId(String playlistId) { this.playlistId = playlistId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }
    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }
    public String getLastTemplateId() { return lastTemplateId; }
    public void setLastTemplateId(String lastTemplateId) { this.lastTemplateId = lastTemplateId; }
    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }
}
