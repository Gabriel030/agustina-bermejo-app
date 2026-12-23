package com.red_escuela.backend.feedback.repository;

import com.red_escuela.backend.feedback.entity.FeedbackAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface FeedbackAttachmentRepository extends JpaRepository<FeedbackAttachment, UUID> {
}
