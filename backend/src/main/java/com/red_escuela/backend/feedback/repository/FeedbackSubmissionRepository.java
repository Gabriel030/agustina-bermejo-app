package com.red_escuela.backend.feedback.repository;

import com.red_escuela.backend.feedback.domain.FeedbackStatus;
import com.red_escuela.backend.feedback.entity.FeedbackSubmission;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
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

    @Query("select s.id from FeedbackSubmission s where s.status = :status and s.outboxMessageId is not null and s.nextAttemptAt <= :now order by s.nextAttemptAt")
    List<UUID> findDueIdsByStatus(@Param("status") FeedbackStatus status, @Param("now") Instant now, Pageable pageable);

    List<FeedbackSubmission> findByStatusAndCreatedAtBefore(FeedbackStatus status, Instant createdAtBefore);

    @Query("select min(s.createdAt) from FeedbackSubmission s where s.status = :status "
            + "and exists (select 1 from FeedbackAttachment a where a.submissionId = s.id and a.uploadedAt is null)")
    Optional<Instant> findOldestCreatedAtWithPendingImageByStatus(@Param("status") FeedbackStatus status);

    @Query("select s.id from FeedbackSubmission s where s.purgedAt is null and ("
            + "(s.status = com.red_escuela.backend.feedback.domain.FeedbackStatus.SENT and s.sentAt <= :cutoff) or "
            + "(s.status in (com.red_escuela.backend.feedback.domain.FeedbackStatus.REJECTED, com.red_escuela.backend.feedback.domain.FeedbackStatus.EXPIRED) and s.createdAt <= :cutoff)) "
            + "order by s.createdAt")
    List<UUID> findIdsToPurgeUpTo(@Param("cutoff") Instant cutoff, Pageable pageable);
}
