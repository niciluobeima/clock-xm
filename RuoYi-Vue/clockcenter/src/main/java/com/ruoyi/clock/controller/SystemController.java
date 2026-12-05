package com.ruoyi.clock.controller;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.clock.domain.dto.ClockDto.TimeSyncConfig;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.system.domain.SysConfig;
import com.ruoyi.system.service.ISysConfigService;

/**
 * 系统：授时中心 + 天气服务（Open-Meteo 实时数据）+ 服务器时间。
 *
 * @author clockcenter
 */
@RestController
@RequestMapping("/clock/system")
public class SystemController extends ClockBaseController
{
    private final TimeSyncConfig timeSync = new TimeSyncConfig();

    private final ISysConfigService configService;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();

    public SystemController(ISysConfigService configService)
    {
        this.configService = configService;
    }

    /** 授时配置 + 服务器时间（授时中心）。 */
    @PreAuthorize("@ss.hasPermi('clock:system:list')")
    @GetMapping("/timesync")
    public AjaxResult getTimeSync()
    {
        Map<String, Object> data = new HashMap<>();
        data.put("timeSync", timeSync);
        data.put("serverTime", new Date());
        data.put("serverTimeLocal", new Date());
        return success(data);
    }

    @PreAuthorize("@ss.hasPermi('clock:system:edit')")
    @PutMapping("/timesync")
    public AjaxResult updateTimeSync(@RequestBody TimeSyncConfig config)
    {
        if (config == null)
        {
            config = new TimeSyncConfig();
        }
        timeSync.source = config.source;
        timeSync.ntpServer = config.ntpServer;
        timeSync.syncIntervalSeconds = config.syncIntervalSeconds;
        return success(timeSync);
    }

    /** 天气服务：接入 Open-Meteo 返回指定城市的实时天气。 */
    @PreAuthorize("@ss.hasPermi('clock:system:list')")
    @GetMapping("/weather")
    public AjaxResult weather(@RequestParam(defaultValue = "深圳") String city)
    {
        Map<String, Object> data = getWeather(city);
        if (data == null)
        {
            Map<String, Object> fallback = new HashMap<>();
            fallback.put("city", city);
            fallback.put("temperature", "--");
            fallback.put("humidity", "--");
            fallback.put("weather", "获取失败");
            fallback.put("forecast", new ArrayList<>());
            return success(fallback);
        }
        data.put("temperature", data.get("temperature") + "°");
        return success(data);
    }

    /** 天气配置：默认城市 + 地点获取方式。 */
    @PreAuthorize("@ss.hasPermi('clock:system:list')")
    @GetMapping("/weather-config")
    public AjaxResult getWeatherConfig()
    {
        Map<String, Object> data = new HashMap<>();
        data.put("defaultCity", getConfigValue("clock.weather.defaultCity", "深圳"));
        data.put("locationMode", getConfigValue("clock.weather.locationMode", "manual"));
        return success(data);
    }

    @PreAuthorize("@ss.hasPermi('clock:system:edit')")
    @PutMapping("/weather-config")
    public AjaxResult updateWeatherConfig(@RequestBody Map<String, String> config)
    {
        if (config != null)
        {
            String city = config.get("defaultCity");
            if (city != null && !city.trim().isEmpty())
            {
                saveConfigValue("clock.weather.defaultCity", "默认城市", city.trim());
            }
            String mode = config.get("locationMode");
            if (mode != null && !mode.trim().isEmpty())
            {
                saveConfigValue("clock.weather.locationMode", "地点获取方式", mode.trim());
            }
        }
        return getWeatherConfig();
    }

    private String getConfigValue(String key, String defaultValue)
    {
        String v = configService.selectConfigByKey(key);
        return (v == null || v.isEmpty()) ? defaultValue : v;
    }

    private void saveConfigValue(String key, String name, String value)
    {
        SysConfig query = new SysConfig();
        query.setConfigKey(key);
        List<SysConfig> list = configService.selectConfigList(query);
        if (list != null && !list.isEmpty())
        {
            SysConfig existing = list.get(0);
            existing.setConfigValue(value);
            configService.updateConfig(existing);
        }
        else
        {
            SysConfig cfg = new SysConfig();
            cfg.setConfigName(name);
            cfg.setConfigKey(key);
            cfg.setConfigValue(value);
            cfg.setConfigType("N");
            configService.insertConfig(cfg);
        }
    }

    // 常见城市经纬度表（优先查表，避免 geocoding 请求不稳定）
    private static final Map<String, double[]> CITY_COORDS = buildCityCoords();

    private static Map<String, double[]> buildCityCoords()
    {
        Map<String, double[]> m = new HashMap<>();
        m.put("北京", new double[]{39.9, 116.4});
        m.put("上海", new double[]{31.2, 121.5});
        m.put("广州", new double[]{23.1, 113.3});
        m.put("深圳", new double[]{22.55, 114.1});
        m.put("杭州", new double[]{30.3, 120.2});
        m.put("南京", new double[]{32.1, 118.8});
        m.put("武汉", new double[]{30.6, 114.3});
        m.put("成都", new double[]{30.7, 104.1});
        m.put("重庆", new double[]{29.6, 106.5});
        m.put("西安", new double[]{34.3, 108.9});
        m.put("天津", new double[]{39.1, 117.2});
        m.put("苏州", new double[]{31.3, 120.6});
        m.put("东莞", new double[]{23.0, 113.7});
        m.put("长沙", new double[]{28.2, 112.9});
        m.put("郑州", new double[]{34.7, 113.6});
        m.put("济南", new double[]{36.7, 117.0});
        m.put("青岛", new double[]{36.1, 120.4});
        m.put("沈阳", new double[]{41.8, 123.4});
        m.put("大连", new double[]{38.9, 121.6});
        m.put("昆明", new double[]{25.0, 102.7});
        m.put("厦门", new double[]{24.5, 118.1});
        m.put("福州", new double[]{26.1, 119.3});
        m.put("合肥", new double[]{31.8, 117.2});
        m.put("南昌", new double[]{28.7, 115.9});
        m.put("贵阳", new double[]{26.6, 106.7});
        m.put("南宁", new double[]{22.8, 108.3});
        m.put("海口", new double[]{20.0, 110.3});
        m.put("石家庄", new double[]{38.0, 114.5});
        m.put("太原", new double[]{37.9, 112.5});
        m.put("哈尔滨", new double[]{45.8, 126.6});
        m.put("长春", new double[]{43.9, 125.3});
        m.put("兰州", new double[]{36.1, 103.8});
        m.put("乌鲁木齐", new double[]{43.8, 87.6});
        m.put("呼和浩特", new double[]{40.8, 111.7});
        m.put("银川", new double[]{38.5, 106.2});
        m.put("西宁", new double[]{36.6, 101.8});
        m.put("拉萨", new double[]{29.6, 91.1});
        m.put("香港", new double[]{22.3, 114.2});
        m.put("澳门", new double[]{22.2, 113.5});
        m.put("台北", new double[]{25.0, 121.5});
        // 补充地级市（约 60 个，覆盖全国主要城市）
        m.put("无锡", new double[]{31.5, 120.3});
        m.put("常州", new double[]{31.8, 119.9});
        m.put("南通", new double[]{32.0, 120.9});
        m.put("徐州", new double[]{34.2, 117.2});
        m.put("扬州", new double[]{32.4, 119.4});
        m.put("盐城", new double[]{33.3, 120.2});
        m.put("镇江", new double[]{32.2, 119.4});
        m.put("泰州", new double[]{32.5, 119.9});
        m.put("连云港", new double[]{34.6, 119.2});
        m.put("淮安", new double[]{33.6, 119.0});
        m.put("宁波", new double[]{29.9, 121.6});
        m.put("温州", new double[]{28.0, 120.7});
        m.put("嘉兴", new double[]{30.7, 120.8});
        m.put("绍兴", new double[]{30.0, 120.6});
        m.put("金华", new double[]{29.1, 119.6});
        m.put("台州", new double[]{28.7, 121.4});
        m.put("湖州", new double[]{30.9, 120.1});
        m.put("衢州", new double[]{28.9, 118.9});
        m.put("丽水", new double[]{28.4, 119.9});
        m.put("芜湖", new double[]{31.3, 118.4});
        m.put("蚌埠", new double[]{32.9, 117.4});
        m.put("安庆", new double[]{30.5, 117.0});
        m.put("泉州", new double[]{24.9, 118.6});
        m.put("漳州", new double[]{24.5, 117.6});
        m.put("莆田", new double[]{25.4, 119.0});
        m.put("九江", new double[]{29.7, 116.0});
        m.put("赣州", new double[]{25.8, 114.9});
        m.put("上饶", new double[]{28.4, 117.9});
        m.put("景德镇", new double[]{29.3, 117.2});
        m.put("烟台", new double[]{37.5, 121.4});
        m.put("潍坊", new double[]{36.7, 119.1});
        m.put("淄博", new double[]{36.8, 118.1});
        m.put("济宁", new double[]{35.4, 116.6});
        m.put("临沂", new double[]{35.1, 118.4});
        m.put("威海", new double[]{37.5, 122.1});
        m.put("日照", new double[]{35.4, 119.5});
        m.put("唐山", new double[]{39.6, 118.2});
        m.put("保定", new double[]{38.9, 115.5});
        m.put("邯郸", new double[]{36.6, 114.5});
        m.put("秦皇岛", new double[]{39.9, 119.6});
        m.put("洛阳", new double[]{34.6, 112.4});
        m.put("南阳", new double[]{33.0, 112.5});
        m.put("新乡", new double[]{35.3, 113.9});
        m.put("开封", new double[]{34.8, 114.3});
        m.put("宜昌", new double[]{30.7, 111.3});
        m.put("襄阳", new double[]{32.0, 112.1});
        m.put("荆州", new double[]{30.3, 112.2});
        m.put("黄石", new double[]{30.2, 115.0});
        m.put("十堰", new double[]{32.6, 110.8});
        m.put("株洲", new double[]{27.8, 113.1});
        m.put("湘潭", new double[]{27.8, 112.9});
        m.put("岳阳", new double[]{29.4, 113.1});
        m.put("常德", new double[]{29.0, 111.7});
        m.put("衡阳", new double[]{26.9, 112.6});
        m.put("郴州", new double[]{25.8, 113.0});
        m.put("佛山", new double[]{23.0, 113.1});
        m.put("珠海", new double[]{22.3, 113.6});
        m.put("中山", new double[]{22.5, 113.4});
        m.put("惠州", new double[]{23.1, 114.4});
        m.put("汕头", new double[]{23.4, 116.7});
        m.put("湛江", new double[]{21.3, 110.4});
        m.put("江门", new double[]{22.6, 113.1});
        m.put("柳州", new double[]{24.3, 109.4});
        m.put("桂林", new double[]{25.3, 110.3});
        m.put("三亚", new double[]{18.3, 109.5});
        m.put("绵阳", new double[]{31.5, 104.7});
        m.put("宜宾", new double[]{28.8, 104.6});
        m.put("泸州", new double[]{28.9, 105.4});
        m.put("遵义", new double[]{27.7, 106.9});
        m.put("包头", new double[]{40.7, 109.8});
        m.put("吉林", new double[]{43.8, 126.5});
        m.put("大庆", new double[]{46.6, 125.0});
        m.put("咸阳", new double[]{34.3, 108.7});
        m.put("宝鸡", new double[]{34.4, 107.1});
        return m;
    }

    // WMO 天气代码 → 中文
    private static String weatherText(int code)
    {
        if (code == 0)
        {
            return "晴";
        }
        if (code <= 2)
        {
            return "多云";
        }
        if (code == 3)
        {
            return "阴";
        }
        if (code <= 48)
        {
            return "雾";
        }
        if (code <= 67)
        {
            return "雨";
        }
        if (code <= 77)
        {
            return "雪";
        }
        if (code <= 82)
        {
            return "阵雨";
        }
        return "雷暴";
    }

    private Map<String, Object> getWeather(String city)
    {
        try
        {
            double lat;
            double lon;
            String name = city;
            double[] coords = CITY_COORDS.get(city);
            if (coords != null)
            {
                lat = coords[0];
                lon = coords[1];
            }
            else
            {
                String geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name="
                        + URLEncoder.encode(city, StandardCharsets.UTF_8) + "&count=1&language=zh";
                String geoJson = get(geoUrl);
                JSONObject geo = JSON.parseObject(geoJson);
                JSONArray results = geo.getJSONArray("results");
                if (results == null || results.isEmpty())
                {
                    return null;
                }
                JSONObject first = results.getJSONObject(0);
                lat = first.getDoubleValue("latitude");
                lon = first.getDoubleValue("longitude");
                String n = first.getString("name");
                if (n != null && !n.isEmpty())
                {
                    name = n;
                }
            }

            String wUrl = "https://api.open-meteo.com/v1/forecast?latitude=" + lat + "&longitude=" + lon
                    + "&current=temperature_2m,relative_humidity_2m,weather_code"
                    + "&daily=weather_code,temperature_2m_max,temperature_2m_min"
                    + "&forecast_days=3&timezone=auto";
            String wJson = get(wUrl);
            JSONObject w = JSON.parseObject(wJson);

            Map<String, Object> result = new HashMap<>();
            result.put("city", name);

            JSONObject cur = w.getJSONObject("current");
            if (cur != null)
            {
                result.put("temperature", (int) Math.round(cur.getDoubleValue("temperature_2m")));
                result.put("humidity", cur.getIntValue("relative_humidity_2m"));
                result.put("weather", weatherText(cur.getIntValue("weather_code")));
            }

            // 近三天预报（今天 + 未来两天）
            List<Map<String, Object>> forecast = new ArrayList<>();
            JSONObject daily = w.getJSONObject("daily");
            if (daily != null)
            {
                JSONArray times = daily.getJSONArray("time");
                JSONArray maxArr = daily.getJSONArray("temperature_2m_max");
                JSONArray minArr = daily.getJSONArray("temperature_2m_min");
                JSONArray codeArr = daily.getJSONArray("weather_code");
                int n = Math.min(3, times == null ? 0 : times.size());
                for (int i = 0; i < n; i++)
                {
                    Map<String, Object> day = new HashMap<>();
                    day.put("date", times.getString(i));
                    day.put("high", (int) Math.round(maxArr.getDoubleValue(i)));
                    day.put("low", (int) Math.round(minArr.getDoubleValue(i)));
                    day.put("weather", weatherText(codeArr.getIntValue(i)));
                    forecast.add(day);
                }
            }
            result.put("forecast", forecast);
            return result;
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private String get(String url) throws Exception
    {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        return response.body();
    }
}
