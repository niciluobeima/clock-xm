package com.ruoyi.clock.mapper;

import java.util.Date;
import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.ruoyi.clock.domain.Command;

/**
 * 命令 Mapper。
 *
 * @author clockcenter
 */
public interface CommandMapper
{
    Command selectByCommandId(String commandId);

    List<Command> selectList(@Param("deviceId") String deviceId, @Param("status") String status, @Param("limit") int limit);

    List<Command> selectPendingByDevice(@Param("deviceId") String deviceId);

    List<Command> selectExpired(@Param("now") Date now);

    int insert(Command command);

    int updateDelivered(@Param("commandId") String commandId, @Param("deliveredAt") Date deliveredAt);

    int updateAck(Command command);

    int updateTimeout(Command command);

    int deleteByCommandId(String commandId);

    int deleteAll();

    int count();

    int countByStatus(@Param("status") String status);
}
