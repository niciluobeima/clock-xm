package com.ruoyi.clock.config;

import java.nio.file.Paths;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * ClockCenter Web 配置：素材静态资源映射 + 定时任务开关。
 * 鉴权已融入若依 JWT（管理接口 @PreAuthorize，设备直连接口在 SecurityConfig 放行）。
 *
 * @author clockcenter
 */
@Configuration
@EnableScheduling
public class ClockWebConfig implements WebMvcConfigurer
{
    private final String uploadDir;

    public ClockWebConfig(@Value("${clock.upload-dir:}") String uploadDir)
    {
        this.uploadDir = uploadDir;
    }

    /** 映射 /uploads/** 到本地素材目录，供前端直接访问上传的图片/视频。 */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry)
    {
        String dir = uploadDir;
        if (dir == null || dir.trim().isEmpty())
        {
            dir = Paths.get(System.getProperty("java.io.tmpdir"), "clockcenter", "uploads").toAbsolutePath().toString();
        }
        String location = Paths.get(dir).toAbsolutePath().toString().replace("\\", "/");
        if (!location.endsWith("/"))
        {
            location = location + "/";
        }
        registry.addResourceHandler("/uploads/**").addResourceLocations("file:" + location);
    }
}
