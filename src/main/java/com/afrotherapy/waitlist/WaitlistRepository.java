package com.afrotherapy.waitlist;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WaitlistRepository extends JpaRepository<WaitlistSignup, String> {

    Optional<WaitlistSignup> findFirstByEmailAndStatusNotOrderByCreatedAtDesc(String email, String status);

    Optional<WaitlistSignup> findByConfirmToken(String confirmToken);

    Optional<WaitlistSignup> findByUnsubscribeToken(String unsubscribeToken);

    long countByEmail(String email);

    List<WaitlistSignup> findAllByOrderByCreatedAtDesc();
}
