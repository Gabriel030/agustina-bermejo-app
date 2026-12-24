package com.red_escuela.backend.platform.entity;

import com.red_escuela.backend.platform.model.OutboxStatus;
import com.red_escuela.backend.platform.domain.OutboundMessage;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Entity
@Table(name = "platform_outbound_message")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PlatformOutboundMessage {

    public static final String REJECTED_PREFIX = "REJECTED:";
    private static final int LAST_ERROR_MAX_LENGTH = 200;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "message_id", nullable = false, updatable = false)
    private UUID messageId;

    @Column(name = "type", nullable = false, updatable = false, length = 40)
    private String type;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(name = "schema_version", nullable = false, updatable = false)
    private Integer schemaVersion;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", nullable = false, updatable = false, columnDefinition = "jsonb")
    private String payload;

    @Column(name = "attempts", nullable = false)
    private int attempts;

    @Column(name = "next_attempt_at", nullable = false)
    private LocalDateTime nextAttemptAt;

    @Column(name = "sent_at")
    private LocalDateTime sentAt;

    @Column(name = "last_error", length = LAST_ERROR_MAX_LENGTH)
    private String lastError;

    public static PlatformOutboundMessage queued(String type, int schemaVersion, String payloadJson, LocalDateTime now) {
        PlatformOutboundMessage message = new PlatformOutboundMessage();
        message.messageId = UUID.randomUUID();
        message.type = type;
        message.schemaVersion = schemaVersion;
        message.payload = payloadJson;
        message.createdAt = now;
        message.nextAttemptAt = now;
        return message;
    }

    public void markSent(LocalDateTime now) {
        sentAt = now;
        lastError = null;
    }

    public void markRejected(String reason) {
        lastError = truncated(REJECTED_PREFIX + reason);
    }

    public void scheduleRetry(String error, LocalDateTime retryAt) {
        attempts++;
        nextAttemptAt = retryAt;
        lastError = truncated(error);
    }

    public int attemptsIncludingNext() {
        return attempts + 1;
    }

    public OutboxStatus status() {
        if (sentAt != null) {
            return OutboxStatus.SENT;
        }
        return isRejected() ? OutboxStatus.REJECTED : OutboxStatus.PENDING;
    }

    public OutboundMessage toOutboundMessage() {
        return new OutboundMessage(messageId, type, schemaVersion, createdAt, payload);
    }

    private boolean isRejected() {
        return lastError != null && lastError.startsWith(REJECTED_PREFIX);
    }

    private static String truncated(String text) {
        return text.length() <= LAST_ERROR_MAX_LENGTH ? text : text.substring(0, LAST_ERROR_MAX_LENGTH);
    }
}
