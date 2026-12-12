package com.afrotherapy.music;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TalentProfileRepository extends JpaRepository<TalentProfile, String> {

    Optional<TalentProfile> findByRoleAndNormalizedName(String role, String normalizedName);

    List<TalentProfile> findAllByOrderByNameAsc();
}
