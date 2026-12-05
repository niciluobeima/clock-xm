package com.ruoyi.clock.controller;

import java.util.Date;
import java.util.Map;
import java.util.UUID;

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
import com.ruoyi.clock.domain.Device;
import com.ruoyi.clock.domain.DeviceGroup;
import com.ruoyi.clock.mapper.DeviceGroupMapper;
import com.ruoyi.clock.mapper.DeviceMapper;
import com.ruoyi.common.core.domain.AjaxResult;

/**
 * 设备分组：自由命名分组（学校按年级、医院按科室、商场按楼层等），支持按组批量下发。
 *
 * @author clockcenter
 */
@RestController
@RequestMapping("/clock/group")
public class DeviceGroupController extends ClockBaseController
{
    private final DeviceGroupMapper groupMapper;

    private final DeviceMapper deviceMapper;

    public DeviceGroupController(DeviceGroupMapper groupMapper, DeviceMapper deviceMapper)
    {
        this.groupMapper = groupMapper;
        this.deviceMapper = deviceMapper;
    }

    /** 分组列表（附带组内设备数、在线数）。 */
    @PreAuthorize("@ss.hasPermi('clock:device:list')")
    @GetMapping("/list")
    public AjaxResult list()
    {
        return success(groupMapper.selectList());
    }

    /** 创建分组。body: {groupName, remark}。 */
    @PreAuthorize("@ss.hasPermi('clock:device:add')")
    @PostMapping
    public AjaxResult create(@RequestBody Map<String, Object> body)
    {
        String groupName = str(body, "groupName");
        if (isBlank(groupName))
        {
            return error(ErrorCode.getMessage(ErrorCode.BAD_REQUEST));
        }
        if (groupMapper.existsByName(groupName, null) > 0)
        {
            return error("分组名已存在：" + groupName);
        }
        DeviceGroup group = new DeviceGroup();
        group.setGroupId("grp-" + shortUuid());
        group.setGroupName(groupName.trim());
        group.setRemark(str(body, "remark"));
        group.setCreatedAt(new Date());
        groupMapper.insert(group);
        return success(group);
    }

    /** 修改分组（改名/备注）。body: {groupName, remark}。 */
    @PreAuthorize("@ss.hasPermi('clock:device:add')")
    @PutMapping("/{groupId}")
    public AjaxResult update(@PathVariable String groupId, @RequestBody Map<String, Object> body)
    {
        DeviceGroup group = groupMapper.selectByGroupId(groupId);
        if (group == null)
        {
            return error(ErrorCode.getMessage(ErrorCode.NOT_FOUND));
        }
        String groupName = str(body, "groupName");
        if (isBlank(groupName))
        {
            return error(ErrorCode.getMessage(ErrorCode.BAD_REQUEST));
        }
        if (groupMapper.existsByName(groupName.trim(), groupId) > 0)
        {
            return error("分组名已存在：" + groupName);
        }
        group.setGroupName(groupName.trim());
        group.setRemark(str(body, "remark"));
        groupMapper.update(group);
        return success();
    }

    /** 删除分组：组内设备自动变为未分组。 */
    @PreAuthorize("@ss.hasPermi('clock:device:remove')")
    @DeleteMapping("/{groupId}")
    public AjaxResult delete(@PathVariable String groupId)
    {
        if (groupMapper.selectByGroupId(groupId) == null)
        {
            return error(ErrorCode.getMessage(ErrorCode.NOT_FOUND));
        }
        deviceMapper.clearGroupByGroupId(groupId);
        groupMapper.deleteByGroupId(groupId);
        return success();
    }

    /** 设备入组/移出。body: {deviceId, groupId}（groupId 为空 = 移出到未分组）。 */
    @PreAuthorize("@ss.hasPermi('clock:device:add')")
    @PutMapping("/device")
    public AjaxResult assignDevice(@RequestBody Map<String, Object> body)
    {
        String deviceId = str(body, "deviceId");
        if (isBlank(deviceId))
        {
            return error(ErrorCode.getMessage(ErrorCode.BAD_REQUEST));
        }
        Device device = deviceMapper.selectByDeviceId(deviceId);
        if (device == null)
        {
            return error(ErrorCode.getMessage(ErrorCode.DEVICE_NOT_FOUND));
        }
        String groupId = str(body, "groupId");
        if (!isBlank(groupId) && groupMapper.selectByGroupId(groupId) == null)
        {
            return error(ErrorCode.getMessage(ErrorCode.NOT_FOUND));
        }
        deviceMapper.updateGroup(deviceId, isBlank(groupId) ? null : groupId);
        return success();
    }

    private static String str(Map<String, Object> body, String key)
    {
        Object v = body == null ? null : body.get(key);
        return v == null ? null : v.toString();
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
