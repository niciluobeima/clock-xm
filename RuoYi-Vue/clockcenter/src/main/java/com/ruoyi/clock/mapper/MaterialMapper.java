package com.ruoyi.clock.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.ruoyi.clock.domain.Material;

/**
 * 素材 Mapper。
 *
 * @author clockcenter
 */
public interface MaterialMapper
{
    List<Material> selectList(@Param("type") String type);

    int count();

    int insert(Material material);

    int deleteByMaterialId(String materialId);
}
