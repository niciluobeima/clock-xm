package com.ruoyi.clock.config;

import java.util.Date;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.ruoyi.clock.domain.ClockTemplate;
import com.ruoyi.clock.mapper.ClockTemplateMapper;

/**
 * 启动种子数据：首次启动时写入示例模板（对应 .NET 版 Program.Seed）。
 *
 * @author clockcenter
 */
@Component
public class ClockInitializer implements ApplicationRunner
{
    private static final Logger log = LoggerFactory.getLogger(ClockInitializer.class);

    private final ClockTemplateMapper templateMapper;

    public ClockInitializer(ClockTemplateMapper templateMapper)
    {
        this.templateMapper = templateMapper;
    }

    @Override
    public void run(ApplicationArguments args)
    {
        try
        {
            seed();
        }
        catch (Exception e)
        {
            // 表不存在时跳过（提示先执行 clockcenter.sql 建表）
            log.warn("ClockCenter 种子数据初始化失败（请确认已执行 clockcenter.sql）：{}", e.getMessage());
        }
    }

    private void seed()
    {
        if (templateMapper.count() == 0)
        {
            insertTemplate("tpl-pointer-01", "指针时钟",
                    "{\"widgets\":[{\"type\":\"clock\",\"style\":\"pointer\",\"props\":{\"showSecond\":true}},{\"type\":\"date\",\"props\":{\"label\":\"标准时间\"}}]}",
                    "LCD 模拟指针表盘");
            insertTemplate("tpl-digital-01", "数字时钟",
                    "{\"widgets\":[{\"type\":\"clock\",\"style\":\"digital\",\"props\":{\"fontSize\":64,\"showDate\":true}}]}",
                    "数字时间显示");
            insertTemplate("tpl-weather-01", "天气时钟",
                    "{\"widgets\":[{\"type\":\"clock\",\"style\":\"digital\",\"props\":{\"fontSize\":52}},{\"type\":\"weather\",\"props\":{\"icon\":\"sunny\",\"temp\":\"26°\",\"city\":\"深圳\",\"weather\":\"晴\"}}]}",
                    "时钟 + 天气组合");
            insertTemplate("tpl-countdown-01", "考试倒计时",
                    "{\"widgets\":[{\"type\":\"countdown\",\"props\":{\"title\":\"距离高考\",\"targetTime\":\"2027-06-07 09:00:00\"}}]}",
                    "倒计时模板");
            insertTemplate("tpl-notice-01", "通知播报",
                    "{\"widgets\":[{\"type\":\"notice\",\"props\":{\"title\":\"重要通知\",\"content\":\"请全体师生到操场集合\"}}]}",
                    "通知模板");
        }
    }

    private void insertTemplate(String templateId, String name, String layoutJson, String remark)
    {
        ClockTemplate t = new ClockTemplate();
        t.setTemplateId(templateId);
        t.setTemplateName(name);
        t.setLayoutJson(layoutJson);
        t.setVersion(1);
        t.setStatus(1);
        t.setRemark(remark);
        t.setCreatedAt(new Date());
        t.setUpdatedAt(new Date());
        templateMapper.insert(t);
    }
}
