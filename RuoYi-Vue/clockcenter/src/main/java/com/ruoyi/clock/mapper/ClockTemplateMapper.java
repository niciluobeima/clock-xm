package com.ruoyi.clock.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.ruoyi.clock.domain.ClockTemplate;

/**
 * 模板 Mapper。
 *
 * @author clockcenter
 */
public interface ClockTemplateMapper
{
    ClockTemplate selectByTemplateId(String templateId);

    List<ClockTemplate> selectAll();

    int count();

    int existsByTemplateId(String templateId);

    int existsByName(@Param("name") String name, @Param("excludeTemplateId") String excludeTemplateId);

    int insert(ClockTemplate template);

    int update(ClockTemplate template);

    int deleteByTemplateId(String templateId);
}
