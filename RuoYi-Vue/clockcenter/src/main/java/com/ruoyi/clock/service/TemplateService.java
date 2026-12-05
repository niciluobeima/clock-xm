package com.ruoyi.clock.service;

import java.util.Date;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.ruoyi.clock.common.ErrorCode;
import com.ruoyi.clock.domain.ClockTemplate;
import com.ruoyi.clock.domain.dto.ClockDto.TemplateRequest;
import com.ruoyi.clock.mapper.ClockTemplateMapper;
import com.ruoyi.clock.mapper.DeviceMapper;

/**
 * 模板服务。
 *
 * @author clockcenter
 */
@Service
public class TemplateService
{
    private final ClockTemplateMapper templateMapper;

    private final DeviceMapper deviceMapper;

    public TemplateService(ClockTemplateMapper templateMapper, DeviceMapper deviceMapper)
    {
        this.templateMapper = templateMapper;
        this.deviceMapper = deviceMapper;
    }

    /** 创建模板。 */
    public CreateResult create(TemplateRequest request)
    {
        CreateResult result = new CreateResult();
        String name = request.templateName == null ? null : request.templateName.trim();
        if (isBlank(name))
        {
            result.code = ErrorCode.BAD_REQUEST;
            return result;
        }
        if (request.layoutJson == null || request.layoutJson.trim().isEmpty())
        {
            result.code = ErrorCode.TEMPLATE_INVALID;
            return result;
        }
        if (templateMapper.existsByName(name, null) > 0)
        {
            result.code = ErrorCode.TEMPLATE_NAME_EXISTS;
            return result;
        }

        ClockTemplate template = new ClockTemplate();
        template.setTemplateId("tpl-" + shortUuid());
        template.setTemplateName(name);
        template.setLayoutJson(request.layoutJson);
        template.setVersion(1);
        template.setStatus(1);
        template.setRemark(request.remark);
        template.setCreatedAt(new Date());
        template.setUpdatedAt(new Date());
        templateMapper.insert(template);

        result.data = template;
        result.code = ErrorCode.OK;
        return result;
    }

    public ClockTemplate get(String templateId)
    {
        return templateMapper.selectByTemplateId(templateId);
    }

    public List<ClockTemplate> list()
    {
        return templateMapper.selectAll();
    }

    /** 更新模板（版本号 +1）。 */
    public UpdateResult update(String templateId, TemplateRequest request)
    {
        UpdateResult result = new UpdateResult();
        ClockTemplate template = templateMapper.selectByTemplateId(templateId);
        if (template == null)
        {
            result.code = ErrorCode.TEMPLATE_NOT_FOUND;
            return result;
        }
        if (request.templateName != null)
        {
            String newName = request.templateName.trim();
            if (templateMapper.existsByName(newName, templateId) > 0)
            {
                result.code = ErrorCode.TEMPLATE_NAME_EXISTS;
                return result;
            }
            template.setTemplateName(newName);
        }
        if (request.layoutJson != null)
        {
            if (request.layoutJson.trim().isEmpty())
            {
                result.code = ErrorCode.TEMPLATE_INVALID;
                return result;
            }
            template.setLayoutJson(request.layoutJson);
        }
        if (request.remark != null)
        {
            template.setRemark(request.remark);
        }
        template.setVersion((template.getVersion() == null ? 0 : template.getVersion()) + 1);
        template.setUpdatedAt(new Date());
        templateMapper.update(template);

        result.data = templateMapper.selectByTemplateId(templateId);
        result.code = ErrorCode.OK;
        return result;
    }

    public int delete(String templateId)
    {
        ClockTemplate template = templateMapper.selectByTemplateId(templateId);
        if (template == null)
        {
            return ErrorCode.TEMPLATE_NOT_FOUND;
        }
        templateMapper.deleteByTemplateId(templateId);
        return ErrorCode.OK;
    }

    /** 统计引用该模板的设备数（当前模板或场景应用前模板命中都算）。 */
    public int countUsage(String templateId)
    {
        return deviceMapper.countByTemplateId(templateId);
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

    public static class CreateResult
    {
        public ClockTemplate data;
        public int code;
    }

    public static class UpdateResult
    {
        public ClockTemplate data;
        public int code;
    }
}
