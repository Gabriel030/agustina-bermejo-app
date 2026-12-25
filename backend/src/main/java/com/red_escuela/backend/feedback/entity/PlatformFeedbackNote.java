package com.red_escuela.backend.feedback.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "platform_feedback_note")
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class PlatformFeedbackNote {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "feedback_id", nullable = false, updatable = false)
    private UUID feedbackId;

    @Column(name = "author_person_id", nullable = false, updatable = false)
    private Long authorPersonId;

    @Column(name = "body", nullable = false, updatable = false, length = 1000)
    private String body;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
