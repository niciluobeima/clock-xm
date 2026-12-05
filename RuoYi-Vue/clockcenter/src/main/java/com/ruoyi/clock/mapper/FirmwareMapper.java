package com.ruoyi.clock.mapper;

import java.util.List;

import com.ruoyi.clock.domain.Firmware;

/**
 * 固件 Mapper。
 *
 * @author clockcenter
 */
public interface FirmwareMapper
{
    List<Firmware> selectAll();

    int count();

    int existsByFirmwareId(String firmwareId);

    Firmware selectByFirmwareId(String firmwareId);

    int insert(Firmware firmware);

    int deleteByFirmwareId(String firmwareId);
}
