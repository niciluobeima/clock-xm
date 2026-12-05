package com.ruoyi.clock.controller;

import java.io.File;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.ruoyi.clock.common.CommandStatus;
import com.ruoyi.clock.common.ErrorCode;
import com.ruoyi.clock.domain.Firmware;
import com.ruoyi.clock.domain.UpgradeTask;
import com.ruoyi.clock.domain.dto.ClockDto.FirmwareRequest;
import com.ruoyi.clock.domain.dto.ClockDto.UpgradeTaskRequest;
import com.ruoyi.clock.mapper.DeviceMapper;
import com.ruoyi.clock.mapper.FirmwareMapper;
import com.ruoyi.clock.mapper.UpgradeTaskMapper;
import com.ruoyi.clock.service.DeviceService;
import com.ruoyi.common.core.domain.AjaxResult;

/**
 * 固件版本 + 升级任务。
 *
 * @author clockcenter
 */
@RestController
@RequestMapping("/clock/firmware")
public class FirmwareController extends ClockBaseController
{
    private final FirmwareMapper firmwareMapper;

    private final UpgradeTaskMapper upgradeTaskMapper;

    private final DeviceMapper deviceMapper;

    private final DeviceService deviceService;

    private final String uploadDir;

    public FirmwareController(FirmwareMapper firmwareMapper, UpgradeTaskMapper upgradeTaskMapper, DeviceMapper deviceMapper,
            DeviceService deviceService,
            @Value("${clock.upload-dir:}") String uploadDir)
    {
        this.firmwareMapper = firmwareMapper;
        this.upgradeTaskMapper = upgradeTaskMapper;
        this.deviceMapper = deviceMapper;
        this.deviceService = deviceService;
        this.uploadDir = uploadDir;
    }

    @PreAuthorize("@ss.hasPermi('clock:firmware:list')")
    @GetMapping("/list")
    public AjaxResult list()
    {
        return success(firmwareMapper.selectAll());
    }

    @PreAuthorize("@ss.hasPermi('clock:firmware:add')")
    @PostMapping
    public AjaxResult create(@RequestBody FirmwareRequest request)
    {
        if (isBlank(request.version) || isBlank(request.fileUrl))
        {
            return error(ErrorCode.getMessage(ErrorCode.BAD_REQUEST));
        }
        Firmware firmware = new Firmware();
        firmware.setFirmwareId("fw-" + shortUuid());
        firmware.setVersion(request.version.trim());
        firmware.setFileUrl(request.fileUrl.trim());
        firmware.setRemark(request.remark);
        firmware.setCreatedAt(new Date());
        firmwareMapper.insert(firmware);
        return success(firmware);
    }

    @PreAuthorize("@ss.hasPermi('clock:firmware:remove')")
    @DeleteMapping("/{firmwareId}")
    public AjaxResult delete(@PathVariable String firmwareId)
    {
        int n = firmwareMapper.deleteByFirmwareId(firmwareId);
        return n > 0 ? success() : error(ErrorCode.getMessage(ErrorCode.NOT_FOUND));
    }

    /** 创建升级任务。 */
    @PreAuthorize("@ss.hasPermi('clock:firmware:add')")
    @PostMapping("/upgrade")
    public AjaxResult createUpgrade(@RequestBody UpgradeTaskRequest request)
    {
        if (isBlank(request.firmwareId) || isBlank(request.deviceId))
        {
            return error(ErrorCode.getMessage(ErrorCode.BAD_REQUEST));
        }
        if (firmwareMapper.existsByFirmwareId(request.firmwareId) == 0)
        {
            return error(ErrorCode.getMessage(ErrorCode.NOT_FOUND));
        }
        if (deviceMapper.selectByDeviceId(request.deviceId) == null)
        {
            return error(ErrorCode.getMessage(ErrorCode.DEVICE_NOT_FOUND));
        }

        UpgradeTask task = new UpgradeTask();
        task.setTaskId("upg-" + shortUuid());
        task.setFirmwareId(request.firmwareId);
        task.setDeviceId(request.deviceId);
        task.setStatus(CommandStatus.PENDING);
        task.setCreatedAt(new Date());
        upgradeTaskMapper.insert(task);
        return success(task);
    }

    @PreAuthorize("@ss.hasPermi('clock:firmware:list')")
    @GetMapping("/upgrade/list")
    public AjaxResult listUpgrade(@RequestParam(required = false) String deviceId)
    {
        return success(upgradeTaskMapper.selectList(blankToNull(deviceId)));
    }

    /** 上传 APK 文件（管理端），存 uploads/apk/，返回访问 URL。 */
    @PreAuthorize("@ss.hasPermi('clock:firmware:add')")
    @PostMapping("/upload")
    public AjaxResult upload(@RequestParam("file") MultipartFile file)
    {
        if (file == null || file.isEmpty())
        {
            return error(ErrorCode.getMessage(ErrorCode.BAD_REQUEST));
        }
        try
        {
            String baseDir = isBlank(uploadDir)
                    ? new File(System.getProperty("java.io.tmpdir"), "clockcenter/uploads").getAbsolutePath()
                    : uploadDir;
            File dir = new File(baseDir, "apk");
            if (!dir.exists())
            {
                dir.mkdirs();
            }
            String fileName = "app_" + System.currentTimeMillis() + ".apk";
            file.transferTo(new File(dir, fileName).getAbsoluteFile());

            Map<String, Object> data = new HashMap<>();
            data.put("url", "/uploads/apk/" + fileName);
            return success(data);
        }
        catch (Exception e)
        {
            return error(ErrorCode.getMessage(ErrorCode.INTERNAL_ERROR));
        }
    }

    /** 设备拉取待执行的升级任务（设备直连，Header X-Device-Secret 鉴权）。返回任务 + 下载 URL。 */
    @GetMapping("/device/{deviceId}/pending-upgrade")
    public AjaxResult pendingUpgrade(@PathVariable String deviceId,
            @RequestHeader(value = "X-Device-Secret", required = false) String secret)
    {
        int code = deviceService.verifySecret(deviceId, secret);
        if (code != ErrorCode.OK)
        {
            return error(ErrorCode.getMessage(code));
        }
        List<UpgradeTask> tasks = upgradeTaskMapper.selectPendingByDeviceId(deviceId);
        if (tasks == null || tasks.isEmpty())
        {
            return success(null);
        }
        UpgradeTask task = tasks.get(0);
        Firmware fw = firmwareMapper.selectByFirmwareId(task.getFirmwareId());
        Map<String, Object> data = new HashMap<>();
        data.put("taskId", task.getTaskId());
        data.put("version", fw == null ? null : fw.getVersion());
        data.put("fileUrl", fw == null ? null : fw.getFileUrl());
        return success(data);
    }

    /** 设备回执升级结果（设备直连）。body: {status: running/done/failed, message}。 */
    @PostMapping("/task/{taskId}/ack")
    public AjaxResult ackUpgrade(@PathVariable String taskId,
            @RequestHeader(value = "X-Device-Id", required = false) String deviceId,
            @RequestHeader(value = "X-Device-Secret", required = false) String secret,
            @RequestBody(required = false) Map<String, Object> body)
    {
        int code = deviceService.verifySecret(deviceId, secret);
        if (code != ErrorCode.OK)
        {
            return error(ErrorCode.getMessage(code));
        }
        UpgradeTask task = upgradeTaskMapper.selectByTaskId(taskId);
        if (task == null)
        {
            return error(ErrorCode.getMessage(ErrorCode.NOT_FOUND));
        }
        if (!task.getDeviceId().equals(deviceId))
        {
            return error(ErrorCode.getMessage(ErrorCode.FORBIDDEN));
        }
        String status = body == null ? null : (String) body.get("status");
        if (!CommandStatus.RUNNING.equals(status) && !CommandStatus.DONE.equals(status) && !CommandStatus.FAILED.equals(status))
        {
            return error(ErrorCode.getMessage(ErrorCode.BAD_REQUEST));
        }
        // 已完成/失败的任务不再重复更新
        if (CommandStatus.DONE.equals(task.getStatus()) || CommandStatus.FAILED.equals(task.getStatus()))
        {
            return success();
        }
        String message = body == null ? null : (String) body.get("message");
        upgradeTaskMapper.updateStatus(taskId, status, message, status.equals(CommandStatus.RUNNING) ? null : new Date());
        return success();
    }

    /** 删除升级任务（管理端）。 */
    @PreAuthorize("@ss.hasPermi('clock:firmware:remove')")
    @DeleteMapping("/task/{taskId}")
    public AjaxResult deleteTask(@PathVariable String taskId)
    {
        int n = upgradeTaskMapper.deleteByTaskId(taskId);
        return n > 0 ? success() : error(ErrorCode.getMessage(ErrorCode.NOT_FOUND));
    }

    private static String blankToNull(String s)
    {
        return isBlank(s) ? null : s;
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
