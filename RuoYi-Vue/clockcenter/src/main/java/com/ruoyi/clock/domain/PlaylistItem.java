package com.ruoyi.clock.domain;

/**
 * 节目单项：某节目单在某星期几的某个时间段播放某个模板。
 *
 * @author clockcenter
 */
public class PlaylistItem
{
    private Long id;
    private String itemId;
    private String playlistId;
    private String templateId;
    private Integer dayOfWeek;   // 1-7 周一至周日
    private String startTime;    // HH:mm
    private String endTime;      // HH:mm，可跨天（start > end 表示跨零点）

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getItemId() { return itemId; }
    public void setItemId(String itemId) { this.itemId = itemId; }
    public String getPlaylistId() { return playlistId; }
    public void setPlaylistId(String playlistId) { this.playlistId = playlistId; }
    public String getTemplateId() { return templateId; }
    public void setTemplateId(String templateId) { this.templateId = templateId; }
    public Integer getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(Integer dayOfWeek) { this.dayOfWeek = dayOfWeek; }
    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }
}
