package com.ruoyi.clock.license;

import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.domain.AjaxResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 软件授权接口：状态查询 + 密钥续期。
 * <p>全部在拦截器白名单内（/license/**），到期状态下仍可访问。</p>
 */
@Anonymous
@RestController
@RequestMapping("/license")
public class LicenseController
{
    private final LicenseService licenseService;

    public LicenseController(LicenseService licenseService)
    {
        this.licenseService = licenseService;
    }

    /** 授权状态（到期页展示 / 前端判断用） */
    @GetMapping("/status")
    public AjaxResult status()
    {
        Map<String, Object> data = new HashMap<>();
        data.put("valid", licenseService.isValid());
        data.put("grace", licenseService.inGrace());
        data.put("graceDays", licenseService.getGraceDays());
        return AjaxResult.success(data);
    }

    /** 提交密钥续期：校验通过才写 license.key */
    @PostMapping("/renew")
    public AjaxResult renew(@RequestBody Map<String, String> body)
    {
        String key = body == null ? null : body.get("key");
        String err = licenseService.renew(key);
        if (err != null)
        {
            return AjaxResult.error(err);
        }
        return AjaxResult.success("激活成功，授权已延长");
    }
}
