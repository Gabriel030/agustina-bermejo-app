package com.red_escuela.backend.feedback.entity;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackStatus;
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
@Table(name = "platform_feedback")
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class PlatformFeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "institute_id", nullable = false, updatable = false)
    private Long instituteId;

    @Column(name = "external_id", nullable = false, updatable = false)
    private UUID externalId;

    @Column(name = "active_role", nullable = false, updatable = false, length = 30)
    private String activeRole;

    @Column(name = "reporter_name", nullable = false, length = 120)
    private String reporterName;

    @Column(name = "reporter_email", nullable = false, length = 254)
    private String reporterEmail;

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

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "expected_attachments", nullable = false, updatable = false, columnDefinition = "jsonb")
    private String expectedAttachments;

    @Column(name = "app_version", length = 40)
    private String appVersion;

    @Column(name = "backend_version", length = 40)
    private String backendVersion;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 10)
    @Builder.Default
    private PlatformFeedbackStatus status = PlatformFeedbackStatus.NEW;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private Instant submittedAt;

    @Column(name = "received_at", nullable = false, updatable = false)
    private Instant receivedAt;

    @Column(name = "status_changed_at")
    private Instant statusChangedAt;
}
