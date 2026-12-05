package com.ruoyi.clock.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.ruoyi.clock.domain.Playlist;

/**
 * 节目单 Mapper。
 *
 * @author clockcenter
 */
public interface PlaylistMapper
{
    List<Playlist> selectAll();

    List<Playlist> selectEnabled();

    Playlist selectByPlaylistId(String playlistId);

    int existsByDeviceId(String deviceId);

    int insert(Playlist playlist);

    int update(Playlist playlist);

    int updateEnabled(@Param("playlistId") String playlistId, @Param("enabled") Integer enabled);

    int updateLastTemplate(@Param("playlistId") String playlistId, @Param("templateId") String templateId);

    int deleteByPlaylistId(String playlistId);
}
