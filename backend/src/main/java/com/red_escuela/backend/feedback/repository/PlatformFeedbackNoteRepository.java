package com.red_escuela.backend.feedback.repository;

import com.red_escuela.backend.feedback.entity.PlatformFeedbackNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PlatformFeedbackNoteRepository extends JpaRepository<PlatformFeedbackNote, UUID> {

    List<PlatformFeedbackNote> findByFeedbackIdOrderByCreatedAtAsc(UUID feedbackId);
}
