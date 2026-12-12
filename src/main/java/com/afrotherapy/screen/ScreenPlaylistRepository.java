package com.afrotherapy.screen;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ScreenPlaylistRepository extends JpaRepository<ScreenPlaylist, String> {

    List<ScreenPlaylist> findByChannelAndStatusOrderByUpdatedAtDesc(String channel, String status);

    List<ScreenPlaylist> findAllByOrderByUpdatedAtDesc();
}
