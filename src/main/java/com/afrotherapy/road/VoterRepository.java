package com.afrotherapy.road;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VoterRepository extends JpaRepository<Voter, String> {
    Optional<Voter> findByEmail(String email);

    Optional<Voter> findByConfirmToken(String confirmToken);

    Optional<Voter> findByReferralCode(String referralCode);

    long countByEmailVerifiedTrue();
}
