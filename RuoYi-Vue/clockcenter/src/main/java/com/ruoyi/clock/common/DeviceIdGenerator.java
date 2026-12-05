package com.ruoyi.clock.common;

import java.util.List;
import java.util.regex.Pattern;

/**
 * 设备标识规则。
 * DeviceId = {prefix}-{region}-{type}-{6位序列号}
 * 例：CLK-SZ-LCD-000001
 *
 * @author clockcenter
 */
public final class DeviceIdGenerator
{
    public static final String DEFAULT_PREFIX = "CLK";

    private static final Pattern DEVICE_ID_PATTERN = Pattern.compile(
            "^[A-Z]{2,8}-[A-Z0-9]{2,8}-[A-Z0-9]{2,8}-\\d{6}$");

    private DeviceIdGenerator()
    {
    }

    /** 校验 DeviceId 是否合法。 */
    public static boolean isValid(String deviceId)
    {
        return deviceId != null && DEVICE_ID_PATTERN.matcher(deviceId).matches();
    }

    /** 根据区域、类型、序号组装 DeviceId。 */
    public static String build(String prefix, String region, String type, int sequence)
    {
        String p = normalize(prefix);
        String r = normalize(region);
        String t = normalize(type);
        return String.format("%s-%s-%s-%06d", p, r, t, sequence);
    }

    /** 从已有 DeviceId 列表中计算下一个序号（该 region+type 分组下递增）。 */
    public static int nextSequence(List<String> existingDeviceIds, String prefix, String region, String type)
    {
        String pfx = String.format("%s-%s-%s-", normalize(prefix), normalize(region), normalize(type));
        int max = 0;
        for (String id : existingDeviceIds)
        {
            if (id != null && id.startsWith(pfx))
            {
                String suffix = id.substring(pfx.length());
                try
                {
                    int n = Integer.parseInt(suffix);
                    if (n > max)
                    {
                        max = n;
                    }
                }
                catch (NumberFormatException ignored)
                {
                    // 忽略非法后缀
                }
            }
        }
        return max + 1;
    }

    /** 归一化：转大写、去空白、去非法字符。 */
    private static String normalize(String s)
    {
        if (s == null)
        {
            return "";
        }
        return s.trim().toUpperCase().replaceAll("[^A-Z0-9]", "");
    }
}
