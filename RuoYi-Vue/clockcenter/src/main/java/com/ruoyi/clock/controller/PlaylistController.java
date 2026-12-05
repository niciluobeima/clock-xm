package com.ruoyi.clock.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruoyi.clock.common.ErrorCode;
import com.ruoyi.clock.domain.dto.ClockDto.PlaylistRequest;
import com.ruoyi.clock.service.PlaylistService;
import com.ruoyi.common.core.domain.AjaxResult;

/**
 * 节目单（轮播计划）：按星期+时间段自动切换模板。
 *
 * @author clockcenter
 */
@RestController
@RequestMapping("/clock/playlist")
public class PlaylistController extends ClockBaseController
{
    private final PlaylistService playlistService;

    public PlaylistController(PlaylistService playlistService)
    {
        this.playlistService = playlistService;
    }

    @PreAuthorize("@ss.hasPermi('clock:playlist:list')")
    @GetMapping("/list")
    public AjaxResult list()
    {
        return success(playlistService.listAll());
    }

    @PreAuthorize("@ss.hasPermi('clock:playlist:add')")
    @PostMapping
    public AjaxResult create(@RequestBody PlaylistRequest request)
    {
        int code = playlistService.create(request);
        return code == ErrorCode.OK ? success() : error(ErrorCode.getMessage(code));
    }

    @PreAuthorize("@ss.hasPermi('clock:playlist:edit')")
    @PutMapping("/{playlistId}")
    public AjaxResult update(@PathVariable String playlistId, @RequestBody PlaylistRequest request)
    {
        int code = playlistService.update(playlistId, request);
        return code == ErrorCode.OK ? success() : error(ErrorCode.getMessage(code));
    }

    @PreAuthorize("@ss.hasPermi('clock:playlist:edit')")
    @PutMapping("/{playlistId}/toggle")
    public AjaxResult toggle(@PathVariable String playlistId, @RequestBody(required = false) PlaylistRequest request)
    {
        boolean enabled = request == null || request.enabled == null || request.enabled;
        int code = playlistService.toggle(playlistId, enabled);
        return code == ErrorCode.OK ? success() : error(ErrorCode.getMessage(code));
    }

    @PreAuthorize("@ss.hasPermi('clock:playlist:remove')")
    @DeleteMapping("/{playlistId}")
    public AjaxResult delete(@PathVariable String playlistId)
    {
        int code = playlistService.delete(playlistId);
        return code == ErrorCode.OK ? success() : error(ErrorCode.getMessage(code));
    }
}
