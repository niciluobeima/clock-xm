package com.ruoyi.clock.service;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.ruoyi.clock.common.CommandAction;
import com.ruoyi.clock.common.ErrorCode;
import com.ruoyi.clock.domain.ClockTemplate;
import com.ruoyi.clock.domain.Device;
import com.ruoyi.clock.domain.Playlist;
import com.ruoyi.clock.domain.PlaylistItem;
import com.ruoyi.clock.domain.dto.ClockDto.CommandRequest;
import com.ruoyi.clock.domain.dto.ClockDto.PlaylistItemRequest;
import com.ruoyi.clock.domain.dto.ClockDto.PlaylistRequest;
import com.ruoyi.clock.mapper.DeviceMapper;
import com.ruoyi.clock.mapper.PlaylistItemMapper;
import com.ruoyi.clock.mapper.PlaylistMapper;

/**
 * 节目单服务：CRUD + 轮播扫描（每分钟由 ClockTask 调用）。
 *
 * @author clockcenter
 */
@Service
public class PlaylistService
{
    private static final Logger log = LoggerFactory.getLogger(PlaylistService.class);

    private final PlaylistMapper playlistMapper;

    private final PlaylistItemMapper itemMapper;

    private final DeviceMapper deviceMapper;

    private final TemplateService templateService;

    private final CommandService commandService;

    public PlaylistService(PlaylistMapper playlistMapper, PlaylistItemMapper itemMapper,
            DeviceMapper deviceMapper, TemplateService templateService, CommandService commandService)
    {
        this.playlistMapper = playlistMapper;
        this.itemMapper = itemMapper;
        this.deviceMapper = deviceMapper;
        this.templateService = templateService;
        this.commandService = commandService;
    }

    // ============ CRUD ============

    public List<Map<String, Object>> listAll()
    {
        List<Playlist> playlists = playlistMapper.selectAll();
        if (playlists.isEmpty())
        {
            return new ArrayList<>();
        }
        List<String> ids = new ArrayList<>();
        for (Playlist p : playlists)
        {
            ids.add(p.getPlaylistId());
        }
        List<PlaylistItem> items = itemMapper.selectByPlaylistIds(ids);
        Map<String, List<Map<String, Object>>> byPlaylist = new HashMap<>();
        for (PlaylistItem it : items)
        {
            byPlaylist.computeIfAbsent(it.getPlaylistId(), k -> new ArrayList<>())
                    .add(itemView(it));
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Playlist p : playlists)
        {
            Map<String, Object> v = new HashMap<>();
            v.put("playlistId", p.getPlaylistId());
            v.put("name", p.getName());
            v.put("deviceId", p.getDeviceId());
            v.put("enabled", p.getEnabled() != null && p.getEnabled() == 1);
            v.put("lastTemplateId", p.getLastTemplateId());
            v.put("createdAt", p.getCreatedAt());
            v.put("items", byPlaylist.getOrDefault(p.getPlaylistId(), new ArrayList<>()));
            result.add(v);
        }
        return result;
    }

    public int create(PlaylistRequest request)
    {
        if (isBlank(request.name) || isBlank(request.deviceId))
        {
            return ErrorCode.BAD_REQUEST;
        }
        if (deviceMapper.selectByDeviceId(request.deviceId) == null)
        {
            return ErrorCode.DEVICE_NOT_FOUND;
        }
        Playlist p = new Playlist();
        p.setPlaylistId("pl-" + shortUuid());
        p.setName(request.name.trim());
        p.setDeviceId(request.deviceId.trim());
        p.setEnabled(request.enabled == null || request.enabled ? 1 : 0);
        p.setCreatedAt(new Date());
        playlistMapper.insert(p);
        replaceItems(p.getPlaylistId(), request.items);
        return ErrorCode.OK;
    }

    public int update(String playlistId, PlaylistRequest request)
    {
        Playlist p = playlistMapper.selectByPlaylistId(playlistId);
        if (p == null)
        {
            return ErrorCode.NOT_FOUND;
        }
        Playlist upd = new Playlist();
        upd.setPlaylistId(playlistId);
        upd.setName(request.name == null ? null : request.name.trim());
        upd.setDeviceId(request.deviceId == null ? null : request.deviceId.trim());
        upd.setEnabled(request.enabled == null ? null : (request.enabled ? 1 : 0));
        playlistMapper.update(upd);
        if (request.items != null)
        {
            replaceItems(playlistId, request.items);
        }
        // 内容变更后重置防重复标记，下轮扫描立即按新节目切换
        playlistMapper.updateLastTemplate(playlistId, null);
        return ErrorCode.OK;
    }

    public int toggle(String playlistId, boolean enabled)
    {
        Playlist p = playlistMapper.selectByPlaylistId(playlistId);
        if (p == null)
        {
            return ErrorCode.NOT_FOUND;
        }
        playlistMapper.updateEnabled(playlistId, enabled ? 1 : 0);
        return ErrorCode.OK;
    }

    public int delete(String playlistId)
    {
        Playlist p = playlistMapper.selectByPlaylistId(playlistId);
        if (p == null)
        {
            return ErrorCode.NOT_FOUND;
        }
        itemMapper.deleteByPlaylistId(playlistId);
        playlistMapper.deleteByPlaylistId(playlistId);
        return ErrorCode.OK;
    }

    private void replaceItems(String playlistId, List<PlaylistItemRequest> items)
    {
        itemMapper.deleteByPlaylistId(playlistId);
        if (items == null)
        {
            return;
        }
        for (PlaylistItemRequest req : items)
        {
            if (req == null || isBlank(req.templateId))
            {
                continue;
            }
            int dow = req.dayOfWeek == null ? 0 : req.dayOfWeek;
            if (dow < 1 || dow > 7)
            {
                continue;
            }
            String start = isBlank(req.startTime) ? "" : req.startTime.trim();
            String end = isBlank(req.endTime) ? "" : req.endTime.trim();
            if (!start.matches("\\d{2}:\\d{2}") || !end.matches("\\d{2}:\\d{2}"))
            {
                continue;
            }
            PlaylistItem it = new PlaylistItem();
            it.setItemId("pli-" + shortUuid());
            it.setPlaylistId(playlistId);
            it.setTemplateId(req.templateId.trim());
            it.setDayOfWeek(dow);
            it.setStartTime(start);
            it.setEndTime(end);
            itemMapper.insert(it);
        }
    }

    // ============ 轮播扫描 ============

    /** 每分钟调用：检查所有启用节目单，到点自动下发切换模板。返回下发命令数。 */
    public int scan()
    {
        List<Playlist> playlists = playlistMapper.selectEnabled();
        if (playlists.isEmpty())
        {
            return 0;
        }
        java.util.Calendar cal = java.util.Calendar.getInstance();
        // Java DAY_OF_WEEK: 1=周日 ... 7=周六 → 1=周一 ... 7=周日
        int dow = ((cal.get(java.util.Calendar.DAY_OF_WEEK) + 5) % 7) + 1;
        String hhmm = new java.text.SimpleDateFormat("HH:mm").format(new Date());

        List<String> ids = new ArrayList<>();
        for (Playlist p : playlists)
        {
            ids.add(p.getPlaylistId());
        }
        List<PlaylistItem> allItems = itemMapper.selectByPlaylistIds(ids);
        Map<String, List<PlaylistItem>> byPlaylist = new HashMap<>();
        for (PlaylistItem it : allItems)
        {
            byPlaylist.computeIfAbsent(it.getPlaylistId(), k -> new ArrayList<>()).add(it);
        }

        int count = 0;
        for (Playlist p : playlists)
        {
            Device d = deviceMapper.selectByDeviceId(p.getDeviceId());
            if (d == null || d.getStatus() == null || d.getStatus() != 1)
            {
                continue;
            }
            PlaylistItem hit = null;
            for (PlaylistItem it : byPlaylist.getOrDefault(p.getPlaylistId(), new ArrayList<>()))
            {
                if (it.getDayOfWeek() == null || it.getDayOfWeek() != dow)
                {
                    continue;
                }
                if (isBetween(hhmm, it.getStartTime(), it.getEndTime()))
                {
                    hit = it;
                    break;
                }
            }
            if (hit == null)
            {
                continue; // 当前时刻无节目，保持现状
            }
            if (hit.getTemplateId().equals(p.getLastTemplateId()))
            {
                continue; // 已下发过，防重复
            }
            ClockTemplate tpl = templateService.get(hit.getTemplateId());
            if (tpl == null || tpl.getStatus() == null || tpl.getStatus() != 1)
            {
                continue; // 模板被删或停用
            }
            CommandRequest req = new CommandRequest();
            req.deviceId = p.getDeviceId();
            req.action = CommandAction.SWITCH_TEMPLATE;
            req.params = new HashMap<>();
            req.params.put("templateId", hit.getTemplateId());
            req.timeoutSeconds = 30;
            CommandService.CreateResult r = commandService.create(req);
            if (r.code == ErrorCode.OK)
            {
                playlistMapper.updateLastTemplate(p.getPlaylistId(), hit.getTemplateId());
                count++;
                log.info("节目单[{}]轮播下发模板 {} → 设备 {}", p.getName(), hit.getTemplateId(), p.getDeviceId());
            }
        }
        return count;
    }

    /** 判断当前时刻是否落在 [start, end] 区间内，支持跨天（start > end）。 */
    private static boolean isBetween(String now, String start, String end)
    {
        if (start == null || end == null)
        {
            return false;
        }
        if (start.compareTo(end) <= 0)
        {
            return now.compareTo(start) >= 0 && now.compareTo(end) < 0;
        }
        // 跨天：如 22:00 ~ 06:30
        return now.compareTo(start) >= 0 || now.compareTo(end) < 0;
    }

    private static Map<String, Object> itemView(PlaylistItem it)
    {
        Map<String, Object> v = new HashMap<>();
        v.put("itemId", it.getItemId());
        v.put("templateId", it.getTemplateId());
        v.put("dayOfWeek", it.getDayOfWeek());
        v.put("startTime", it.getStartTime());
        v.put("endTime", it.getEndTime());
        return v;
    }

    private static boolean isBlank(String s)
    {
        return s == null || s.trim().isEmpty();
    }

    private static String shortUuid()
    {
        String u = UUID.randomUUID().toString().replace("-", "");
        return u.substring(0, 12);
    }
}
