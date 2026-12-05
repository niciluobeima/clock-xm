package com.ruoyi.clock.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruoyi.clock.common.CommandStatus;
import com.ruoyi.clock.domain.dto.ClockDto.DashboardStats;
import com.ruoyi.clock.mapper.AlarmMapper;
import com.ruoyi.clock.mapper.ClockTemplateMapper;
import com.ruoyi.clock.mapper.CommandMapper;
import com.ruoyi.clock.mapper.DeviceMapper;
import com.ruoyi.clock.mapper.FirmwareMapper;
import com.ruoyi.clock.mapper.MaterialMapper;
import com.ruoyi.clock.mapper.SceneMapper;
import com.ruoyi.common.core.domain.AjaxResult;

/**
 * 仪表盘：全局概览统计。
 *
 * @author clockcenter
 */
@RestController
@RequestMapping("/clock/dashboard")
public class DashboardController extends ClockBaseController
{
    private final DeviceMapper deviceMapper;

    private final ClockTemplateMapper templateMapper;

    private final CommandMapper commandMapper;

    private final AlarmMapper alarmMapper;

    private final SceneMapper sceneMapper;

    private final MaterialMapper materialMapper;

    private final FirmwareMapper firmwareMapper;

    public DashboardController(DeviceMapper deviceMapper, ClockTemplateMapper templateMapper,
            CommandMapper commandMapper, AlarmMapper alarmMapper, SceneMapper sceneMapper,
            MaterialMapper materialMapper, FirmwareMapper firmwareMapper)
    {
        this.deviceMapper = deviceMapper;
        this.templateMapper = templateMapper;
        this.commandMapper = commandMapper;
        this.alarmMapper = alarmMapper;
        this.sceneMapper = sceneMapper;
        this.materialMapper = materialMapper;
        this.firmwareMapper = firmwareMapper;
    }

    @GetMapping("/stats")
    public AjaxResult stats()
    {
        DashboardStats s = new DashboardStats();
        s.deviceTotal = deviceMapper.count();
        s.deviceOnline = deviceMapper.countOnline();
        s.deviceOffline = s.deviceTotal - s.deviceOnline;
        s.templateTotal = templateMapper.count();
        s.commandTotal = commandMapper.count();
        s.commandPending = commandMapper.countByStatus(CommandStatus.PENDING);
        s.alarmTotal = alarmMapper.count();
        s.alarmUnhandled = alarmMapper.countUnhandled();
        s.sceneTotal = sceneMapper.count();
        s.materialTotal = materialMapper.count();
        s.firmwareTotal = firmwareMapper.count();
        return success(s);
    }
}
