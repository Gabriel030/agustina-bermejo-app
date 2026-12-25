package com.red_escuela.backend.feedback.entity;

import com.red_escuela.backend.feedback.domain.FeedbackStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "feedback_submission")
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class FeedbackSubmission {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "submitted_by_person_id", nullable = false, updatable = false)
    private Long submittedByPersonId;

    @Column(name = "active_role", nullable = false, updatable = false, length = 30)
    private String activeRole;

    @Column(name = "title", nullable = false, length = 120)
    private String title;

    @Column(name = "detail", nullable = false, length = 4000)
    private String detail;

    @Column(name = "about_screen", nullable = false, updatable = false)
    private boolean aboutScreen;

    @Column(name = "screen_pattern", updatable = false, length = 200)
    private String screenPattern;

    @Column(name = "screen_name", updatable = false, length = 160)
    private String screenName;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "client_context", nullable = false, columnDefinition = "jsonb")
    private String clientContext;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "recent_errors", nullable = false, columnDefinition = "jsonb")
    private String recentErrors;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 12)
    @Builder.Default
    private FeedbackStatus status = FeedbackStatus.PENDING;

    @Column(name = "attempts", nullable = false)
    @Builder.Default
    private int attempts = 0;

    @Column(name = "next_attempt_at", nullable = false)
    private Instant nextAttemptAt;

    @Column(name = "last_error_code", length = 40)
    private String lastErrorCode;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "outbox_message_id")
    private UUID outboxMessageId;

    @Column(name = "purged_at")
    private Instant purgedAt;

    public boolean isPurged() {
        return purgedAt != null;
    }

    public void purgeContent(Instant purgedAt) {
        this.title = "";
        this.detail = "";
        this.clientContext = "{}";
        this.recentErrors = "[]";
        this.purgedAt = purgedAt;
    }
}
