package com.red_escuela.backend.feedback.repository;

import com.red_escuela.backend.feedback.domain.FeedbackStatus;
import com.red_escuela.backend.feedback.entity.FeedbackAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface FeedbackAttachmentRepository extends JpaRepository<FeedbackAttachment, UUID> {

    List<FeedbackAttachment> findBySubmissionIdOrderByPosition(UUID submissionId);

    List<FeedbackAttachment> findBySubmissionIdAndUploadedAtIsNullOrderByPosition(UUID submissionId);

    @Query("select count(a) from FeedbackAttachment a where a.uploadedAt is null "
            + "and exists (select 1 from FeedbackSubmission s where s.id = a.submissionId and s.status = :status)")
    long countPendingImagesOfSubmissionsWithStatus(@Param("status") FeedbackStatus status);
}
