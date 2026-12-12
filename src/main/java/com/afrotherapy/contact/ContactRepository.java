package com.afrotherapy.contact;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ContactRepository extends JpaRepository<ContactMessage, String> {

    Optional<ContactMessage> findFirstByEmail(String email);

    List<ContactMessage> findAllByOrderByCreatedAtDesc();
}
