package com.ruoyi.clock.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.ruoyi.clock.domain.PlaylistItem;

/**
 * 节目单项 Mapper。
 *
 * @author clockcenter
 */
public interface PlaylistItemMapper
{
    List<PlaylistItem> selectByPlaylistId(String playlistId);

    List<PlaylistItem> selectByPlaylistIds(@Param("ids") List<String> playlistIds);

    int insert(PlaylistItem item);

    int deleteByPlaylistId(String playlistId);
}
