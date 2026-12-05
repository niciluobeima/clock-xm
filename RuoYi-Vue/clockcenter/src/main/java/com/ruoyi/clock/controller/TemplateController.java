package com.ruoyi.clock.controller;

import java.util.ArrayList;
import java.util.List;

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
import com.ruoyi.clock.domain.ClockTemplate;
import com.ruoyi.clock.domain.dto.ClockDto.TemplateRequest;
import com.ruoyi.clock.domain.dto.ClockDto.TemplateViewModel;
import com.ruoyi.clock.service.TemplateService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;

/**
 * 模板接口。
 *
 * @author clockcenter
 */
@RestController
@RequestMapping("/clock/template")
public class TemplateController extends ClockBaseController
{
    private final TemplateService templateService;

    public TemplateController(TemplateService templateService)
    {
        this.templateService = templateService;
    }

    /** 创建模板（管理端）。 */
    @PreAuthorize("@ss.hasPermi('clock:template:add')")
    @Log(title = "模板管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult create(@RequestBody TemplateRequest request)
    {
        TemplateService.CreateResult r = templateService.create(request);
        if (r.code == ErrorCode.OK)
        {
            return success(toView(r.data));
        }
        return error(ErrorCode.getMessage(r.code));
    }

    /** 模板列表（管理端）。 */
    @PreAuthorize("@ss.hasPermi('clock:template:list')")
    @GetMapping("/list")
    public AjaxResult list()
    {
        List<ClockTemplate> list = templateService.list();
        List<TemplateViewModel> view = new ArrayList<>();
        for (ClockTemplate t : list)
        {
            view.add(toView(t));
        }
        return success(view);
    }

    /** 模板详情（管理端）。 */
    @PreAuthorize("@ss.hasPermi('clock:template:query')")
    @GetMapping("/{templateId}")
    public AjaxResult get(@PathVariable String templateId)
    {
        ClockTemplate t = templateService.get(templateId);
        return t == null ? error(ErrorCode.getMessage(ErrorCode.TEMPLATE_NOT_FOUND)) : success(toView(t));
    }

    /** 统计引用该模板的设备数（删除前引用检查用）。 */
    @PreAuthorize("@ss.hasPermi('clock:template:query')")
    @GetMapping("/{templateId}/usage")
    public AjaxResult usage(@PathVariable String templateId)
    {
        int count = templateService.countUsage(templateId);
        java.util.Map<String, Object> data = new java.util.HashMap<>();
        data.put("count", count);
        return success(data);
    }

    /** 更新模板（版本 +1，管理端）。 */
    @PreAuthorize("@ss.hasPermi('clock:template:edit')")
    @Log(title = "模板管理", businessType = BusinessType.UPDATE)
    @PutMapping("/{templateId}")
    public AjaxResult update(@PathVariable String templateId, @RequestBody TemplateRequest request)
    {
        TemplateService.UpdateResult r = templateService.update(templateId, request);
        return r.code == ErrorCode.OK ? success(toView(r.data)) : error(ErrorCode.getMessage(r.code));
    }

    /** 删除模板（管理端）。 */
    @PreAuthorize("@ss.hasPermi('clock:template:remove')")
    @Log(title = "模板管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{templateId}")
    public AjaxResult delete(@PathVariable String templateId)
    {
        int code = templateService.delete(templateId);
        if (code == ErrorCode.OK)
        {
            return success();
        }
        return error(ErrorCode.getMessage(code));
    }

    private static TemplateViewModel toView(ClockTemplate t)
    {
        TemplateViewModel v = new TemplateViewModel();
        v.templateId = t.getTemplateId();
        v.templateName = t.getTemplateName();
        v.layoutJson = t.getLayoutJson();
        v.version = t.getVersion();
        v.status = t.getStatus();
        v.remark = t.getRemark();
        v.createdAt = t.getCreatedAt();
        return v;
    }
}
