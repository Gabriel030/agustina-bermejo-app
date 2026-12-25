package com.red_escuela.backend.feedback.repository;

import com.red_escuela.backend.feedback.entity.PlatformFeedback;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface PlatformFeedbackRepository extends JpaRepository<PlatformFeedback, UUID> {

    Optional<PlatformFeedback> findByInstituteIdAndExternalId(Long instituteId, UUID externalId);

    boolean existsByInstituteIdAndExternalId(Long instituteId, UUID externalId);

    long countByInstituteIdAndReceivedAtGreaterThanEqual(Long instituteId, Instant receivedAtFrom);
}
