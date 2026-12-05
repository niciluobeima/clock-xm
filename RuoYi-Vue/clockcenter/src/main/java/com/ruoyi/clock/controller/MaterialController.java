package com.ruoyi.clock.controller;

import java.io.File;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.ruoyi.clock.common.ErrorCode;
import com.ruoyi.clock.domain.Material;
import com.ruoyi.clock.domain.dto.ClockDto.MaterialRequest;
import com.ruoyi.clock.mapper.MaterialMapper;
import com.ruoyi.common.core.domain.AjaxResult;

/**
 * 素材库（图片/视频/文字，供模板引用）。
 *
 * @author clockcenter
 */
@RestController
@RequestMapping("/clock/material")
public class MaterialController extends ClockBaseController
{
    private final MaterialMapper materialMapper;

    private final String uploadDir;

    public MaterialController(MaterialMapper materialMapper,
            @Value("${clock.upload-dir:}") String uploadDir)
    {
        this.materialMapper = materialMapper;
        this.uploadDir = uploadDir;
    }

    @PreAuthorize("@ss.hasPermi('clock:material:list')")
    @GetMapping("/list")
    public AjaxResult list(@RequestParam(required = false) String type)
    {
        return success(materialMapper.selectList(blankToNull(type)));
    }

    @PreAuthorize("@ss.hasPermi('clock:material:add')")
    @PostMapping
    public AjaxResult create(@RequestBody MaterialRequest request)
    {
        if (isBlank(request.name) || isBlank(request.url))
        {
            return error(ErrorCode.getMessage(ErrorCode.BAD_REQUEST));
        }
        Material material = new Material();
        material.setMaterialId("mat-" + shortUuid());
        material.setName(request.name.trim());
        material.setType(request.type);
        material.setUrl(request.url.trim());
        material.setRemark(request.remark);
        material.setCreatedAt(new Date());
        materialMapper.insert(material);
        return success(material);
    }

    /** 上传本地图片/视频到服务器，返回可访问 URL（自动判断类型）。 */
    @PreAuthorize("@ss.hasPermi('clock:material:add')")
    @PostMapping("/upload")
    public AjaxResult upload(@RequestParam("file") MultipartFile file)
    {
        if (file == null || file.isEmpty())
        {
            return error(ErrorCode.getMessage(ErrorCode.BAD_REQUEST));
        }
        if (file.getSize() > 50L * 1024 * 1024)
        {
            return error(ErrorCode.getMessage(ErrorCode.BAD_REQUEST));
        }

        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String ext = "";
        int dot = original.lastIndexOf('.');
        if (dot >= 0)
        {
            ext = original.substring(dot).toLowerCase(Locale.ROOT);
        }

        String[] imageExts = { ".jpg", ".jpeg", ".png", ".gif", ".webp", ".bmp", ".svg" };
        String[] videoExts = { ".mp4", ".webm", ".mov", ".avi", ".mkv" };
        String type;
        if (contains(imageExts, ext))
        {
            type = "image";
        }
        else if (contains(videoExts, ext))
        {
            type = "video";
        }
        else
        {
            return error(ErrorCode.getMessage(ErrorCode.BAD_REQUEST));
        }

        try
        {
            String baseDir = isBlank(uploadDir) ? new File(System.getProperty("java.io.tmpdir"), "clockcenter/uploads").getAbsolutePath() : uploadDir;
            File dir = new File(baseDir);
            if (!dir.exists())
            {
                dir.mkdirs();
            }
            String fileName = UUID.randomUUID().toString().replace("-", "") + ext;
            File target = new File(dir, fileName);
            file.transferTo(target.getAbsoluteFile());

            Map<String, Object> data = new HashMap<>();
            data.put("url", "/uploads/" + fileName);
            data.put("type", type);
            data.put("fileName", fileName);
            return success(data);
        }
        catch (Exception e)
        {
            return error(ErrorCode.getMessage(ErrorCode.INTERNAL_ERROR));
        }
    }

    @PreAuthorize("@ss.hasPermi('clock:material:remove')")
    @DeleteMapping("/{materialId}")
    public AjaxResult delete(@PathVariable String materialId)
    {
        int n = materialMapper.deleteByMaterialId(materialId);
        return n > 0 ? success() : error(ErrorCode.getMessage(ErrorCode.NOT_FOUND));
    }

    private static boolean contains(String[] arr, String s)
    {
        for (String a : arr)
        {
            if (a.equals(s))
            {
                return true;
            }
        }
        return false;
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
