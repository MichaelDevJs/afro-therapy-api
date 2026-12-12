package com.afrotherapy.application;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApplicationRepository extends JpaRepository<ProgrammeApplication, String> {

    List<ProgrammeApplication> findAllByOrderByCreatedAtDesc();
}
