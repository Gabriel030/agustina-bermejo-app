package com.red_escuela.backend.feedback.repository;

import com.red_escuela.backend.feedback.domain.FeedbackStatus;
import com.red_escuela.backend.feedback.entity.FeedbackSubmission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface FeedbackSubmissionRepository extends JpaRepository<FeedbackSubmission, UUID> {

    Optional<FeedbackSubmission> findFirstBySubmittedByPersonIdAndTitleAndDetailAndCreatedAtGreaterThanEqualOrderByCreatedAtDesc(
            Long submittedByPersonId, String title, String detail, Instant createdAtFrom);

    Optional<FeedbackSubmission> findFirstBySubmittedByPersonIdAndCreatedAtGreaterThanEqualOrderByCreatedAtAsc(
            Long submittedByPersonId, Instant createdAtFrom);

    long countBySubmittedByPersonIdAndCreatedAtGreaterThanEqual(Long submittedByPersonId, Instant createdAtFrom);

    long countBySubmittedByPersonIdAndStatus(Long submittedByPersonId, FeedbackStatus status);

    long countByStatus(FeedbackStatus status);
}
