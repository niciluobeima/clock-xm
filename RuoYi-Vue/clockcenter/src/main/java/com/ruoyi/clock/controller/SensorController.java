package com.ruoyi.clock.controller;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruoyi.clock.common.ErrorCode;
import com.ruoyi.clock.common.SecretHasher;
import com.ruoyi.clock.domain.Device;
import com.ruoyi.clock.domain.Sensor;
import com.ruoyi.clock.mapper.DeviceMapper;
import com.ruoyi.clock.mapper.SensorMapper;
import com.ruoyi.clock.service.DeviceService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.StringUtils;

/**
 * 温湿度采集盒：
 * 采集盒直连上报（数据入库：最新值 + 历史）→ 设备绑定采集盒 → 屏模板组件轮询最新值显示。
 *
 * @author clockcenter
 */
@RestController
@RequestMapping("/clock/sensor")
public class SensorController extends ClockBaseController
{
    private final SensorMapper sensorMapper;

    private final DeviceMapper deviceMapper;

    private final DeviceService deviceService;

    public SensorController(SensorMapper sensorMapper, DeviceMapper deviceMapper, DeviceService deviceService)
    {
        this.sensorMapper = sensorMapper;
        this.deviceMapper = deviceMapper;
        this.deviceService = deviceService;
    }

    /** 管理台：采集盒列表。 */
    @PreAuthorize("@ss.hasPermi('clock:sensor:list')")
    @GetMapping("/list")
    public AjaxResult list(@RequestParam(required = false) String sensorName)
    {
        List<Sensor> list = sensorMapper.selectList(sensorName);
        List<Map<String, Object>> data = new ArrayList<>();
        for (Sensor s : list)
        {
            Map<String, Object> m = new HashMap<>();
            m.put("sensorId", s.getSensorId());
            m.put("sensorName", s.getSensorName());
            m.put("temp", s.getTemp());
            m.put("humidity", s.getHumidity());
            m.put("lastReportTime", s.getLastReportTime());
            m.put("status", s.getStatus());
            m.put("remark", s.getRemark());
            m.put("createdAt", s.getCreatedAt());
            data.add(m);
        }
        return success(data);
    }

    /** 管理台：新增采集盒（生成 sensorId + 密钥，密钥仅返回这一次明文，库中存哈希）。 */
    @PreAuthorize("@ss.hasPermi('clock:sensor:add')")
    @Log(title = "温湿度采集盒", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody Map<String, Object> body)
    {
        String name = body == null ? null : (String) body.get("sensorName");
        if (StringUtils.isBlank(name))
        {
            return error("采集盒名称不能为空");
        }
        String secret = SecretHasher.generateSecret();
        Sensor s = new Sensor();
        s.setSensorId("SNR-" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 10));
        s.setSensorName(name.trim());
        s.setSensorSecret(SecretHasher.hash(secret));
        s.setStatus(body != null && body.get("status") instanceof Number ? ((Number) body.get("status")).intValue() : 1);
        s.setRemark(body == null ? null : (String) body.get("remark"));
        s.setCreatedAt(new Date());
        sensorMapper.insert(s);

        Map<String, Object> data = new HashMap<>();
        data.put("sensorId", s.getSensorId());
        data.put("sensorSecret", secret); // 仅此一次返回明文
        return success(data);
    }

    /** 管理台：修改采集盒（名称/状态/备注）。 */
    @PreAuthorize("@ss.hasPermi('clock:sensor:edit')")
    @Log(title = "温湿度采集盒", businessType = BusinessType.UPDATE)
    @PutMapping("/{sensorId}")
    public AjaxResult update(@PathVariable String sensorId, @RequestBody Map<String, Object> body)
    {
        if (sensorMapper.selectBySensorId(sensorId) == null)
        {
            return error("采集盒不存在");
        }
        Sensor s = new Sensor();
        s.setSensorId(sensorId);
        if (body != null)
        {
            if (body.get("sensorName") != null) s.setSensorName((String) body.get("sensorName"));
            if (body.get("status") instanceof Number) s.setStatus(((Number) body.get("status")).intValue());
            if (body.get("remark") != null) s.setRemark((String) body.get("remark"));
        }
        sensorMapper.update(s);
        return success();
    }

    /** 管理台：删除采集盒。 */
    @PreAuthorize("@ss.hasPermi('clock:sensor:remove')")
    @Log(title = "温湿度采集盒", businessType = BusinessType.DELETE)
    @DeleteMapping("/{sensorIds}")
    public AjaxResult remove(@PathVariable String[] sensorIds)
    {
        sensorMapper.deleteByIds(sensorIds);
        return success();
    }

    /** 管理台：把某台屏绑定到本采集盒。body: {deviceId} */
    @PreAuthorize("@ss.hasPermi('clock:sensor:edit')")
    @Log(title = "温湿度采集盒", businessType = BusinessType.UPDATE)
    @PutMapping("/{sensorId}/bind")
    public AjaxResult bind(@PathVariable String sensorId, @RequestBody(required = false) Map<String, Object> body)
    {
        if (sensorMapper.selectBySensorId(sensorId) == null)
        {
            return error("采集盒不存在");
        }
        String deviceId = body == null ? null : (String) body.get("deviceId");
        if (StringUtils.isBlank(deviceId))
        {
            return error("缺少设备 ID");
        }
        if (deviceMapper.selectByDeviceId(deviceId) == null)
        {
            return error("设备不存在");
        }
        deviceMapper.updateSensor(deviceId, sensorId);
        return success();
    }

    /** 管理台：解除某台屏的采集盒绑定。body: {deviceId} */
    @PreAuthorize("@ss.hasPermi('clock:sensor:edit')")
    @Log(title = "温湿度采集盒", businessType = BusinessType.UPDATE)
    @PutMapping("/{sensorId}/unbind")
    public AjaxResult unbind(@PathVariable String sensorId, @RequestBody(required = false) Map<String, Object> body)
    {
        String deviceId = body == null ? null : (String) body.get("deviceId");
        if (StringUtils.isBlank(deviceId))
        {
            return error("缺少设备 ID");
        }
        Device device = deviceMapper.selectByDeviceId(deviceId);
        if (device == null || !sensorId.equals(device.getSensorId()))
        {
            return error("该屏未绑定此采集盒");
        }
        deviceMapper.updateSensor(deviceId, null);
        return success();
    }

    /**
     * 采集盒直连上报（permitAll）。
     * 鉴权支持两种方式：Header X-Sensor-Id/X-Sensor-Secret（HTTP 客户端如 ESP8266 用），
     * 或 body 内带 sensorId/secret（串口服务器 HTTP Client 模式配不了自定义 Header，如 USR-N510）。
     * body: {sensorId, secret, temp, humidity}。数据入库（最新+历史）。
     */
    @PostMapping("/report")
    public AjaxResult report(@RequestHeader(value = "X-Sensor-Id", required = false) String sensorId,
            @RequestHeader(value = "X-Sensor-Secret", required = false) String secret,
            @RequestBody(required = false) Map<String, Object> body)
    {
        // body 里带凭证时优先用 body（串口服务器 HTTP 透传场景）
        if (body != null && body.get("sensorId") != null)
        {
            sensorId = (String) body.get("sensorId");
        }
        if (body != null && body.get("secret") != null)
        {
            secret = (String) body.get("secret");
        }
        if (StringUtils.isBlank(sensorId) || StringUtils.isBlank(secret))
        {
            return error("缺少采集盒凭证");
        }
        Sensor sensor = sensorMapper.selectBySensorId(sensorId);
        if (sensor == null)
        {
            return error("采集盒不存在");
        }
        if (sensor.getStatus() == null || sensor.getStatus() != 1)
        {
            return error("采集盒已停用");
        }
        if (!SecretHasher.verify(secret, sensor.getSensorSecret()))
        {
            return error("采集盒密钥错误");
        }
        if (body == null)
        {
            return error("缺少数据");
        }
        BigDecimal temp = toDecimal(body.get("temp"));
        BigDecimal humidity = toDecimal(body.get("humidity"));
        if (temp == null && humidity == null)
        {
            return error("缺少温湿度数据");
        }
        Date now = new Date();
        sensorMapper.updateReading(sensorId, temp, humidity, now);
        sensorMapper.insertReading(sensorId, temp, humidity, now);
        return success();
    }

    /** 屏（设备）直连查询：返回绑定采集盒的最新值（permitAll，X-Device-Secret 鉴权）。 */
    @GetMapping("/{deviceId}/latest")
    public AjaxResult latest(@PathVariable String deviceId,
            @RequestHeader(value = "X-Device-Secret", required = false) String secret)
    {
        int code = deviceService.verifySecret(deviceId, secret);
        if (code != ErrorCode.OK)
        {
            return error(ErrorCode.getMessage(code));
        }
        Device device = deviceMapper.selectByDeviceId(deviceId);
        Map<String, Object> data = new HashMap<>();
        String sensorId = device.getSensorId();
        data.put("sensorId", sensorId);
        if (StringUtils.isBlank(sensorId))
        {
            data.put("bound", false);
            return success(data);
        }
        Sensor sensor = sensorMapper.selectBySensorId(sensorId);
        data.put("bound", true);
        if (sensor == null)
        {
            data.put("online", false);
            return success(data);
        }
        // 3 分钟内上报过视为有效数据
        boolean fresh = sensor.getLastReportTime() != null
                && System.currentTimeMillis() - sensor.getLastReportTime().getTime() < 180_000;
        data.put("online", fresh);
        data.put("sensorName", sensor.getSensorName());
        data.put("temp", sensor.getTemp());
        data.put("humidity", sensor.getHumidity());
        data.put("lastReportTime", sensor.getLastReportTime());
        return success(data);
    }

    private static BigDecimal toDecimal(Object v)
    {
        if (v instanceof Number)
        {
            return new BigDecimal(((Number) v).doubleValue()).setScale(2, java.math.RoundingMode.HALF_UP);
        }
        if (v instanceof String)
        {
            try
            {
                return new BigDecimal(((String) v).trim()).setScale(2, java.math.RoundingMode.HALF_UP);
            }
            catch (Exception e)
            {
                return null;
            }
        }
        return null;
    }
}
