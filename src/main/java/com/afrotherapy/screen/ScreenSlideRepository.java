package com.afrotherapy.screen;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ScreenSlideRepository extends JpaRepository<ScreenSlide, String> {

    List<ScreenSlide> findByPlaylistIdOrderBySortOrderAsc(String playlistId);
}
