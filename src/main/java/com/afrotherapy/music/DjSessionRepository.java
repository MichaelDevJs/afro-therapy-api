package com.afrotherapy.music;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DjSessionRepository extends JpaRepository<DjSession, String> {

    Optional<DjSession> findBySessionNumber(int sessionNumber);
}
