package com.ruoyi.clock.mapper;

import java.util.List;

import com.ruoyi.clock.domain.Scene;
import com.ruoyi.clock.domain.SceneDevice;

/**
 * 场景 Mapper。
 *
 * @author clockcenter
 */
public interface SceneMapper
{
    Scene selectBySceneId(String sceneId);

    List<Scene> selectAll();

    int count();

    int insert(Scene scene);

    int update(Scene scene);

    int deleteBySceneId(String sceneId);

    // ===== 场景-设备模板映射 =====

    List<SceneDevice> selectDevicesBySceneId(String sceneId);

    int insertDevice(SceneDevice device);

    int deleteDevicesBySceneId(String sceneId);
}
