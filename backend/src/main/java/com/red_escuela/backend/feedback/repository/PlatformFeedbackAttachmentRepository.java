package com.red_escuela.backend.feedback.repository;

import com.red_escuela.backend.feedback.entity.PlatformFeedbackAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PlatformFeedbackAttachmentRepository extends JpaRepository<PlatformFeedbackAttachment, UUID> {

    Optional<PlatformFeedbackAttachment> findByFeedbackIdAndPosition(UUID feedbackId, short position);
}
