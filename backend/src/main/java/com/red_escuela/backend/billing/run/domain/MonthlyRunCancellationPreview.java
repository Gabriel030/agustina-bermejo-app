package com.red_escuela.backend.billing.run.domain;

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

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "monthly_run_cancellation_preview")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MonthlyRunCancellationPreview {
    public static final Duration VALIDITY = Duration.ofMinutes(15);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "monthly_invoice_run_id", nullable = false, updatable = false)
    private Long monthlyInvoiceRunId;

    @Column(name = "created_by_person_id", nullable = false, updatable = false)
    private Long createdByPersonId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "expires_at", nullable = false, updatable = false)
    private LocalDateTime expiresAt;

    @Column(name = "fingerprint", nullable = false, updatable = false)
    private String fingerprint;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "cancellable_invoice_ids", nullable = false, updatable = false, columnDefinition = "bigint[]")
    private List<Long> cancellableInvoiceIds;

    @Column(name = "skipped_count", nullable = false, updatable = false)
    private int skippedCount;

    @Column(name = "executed_at")
    private LocalDateTime executedAt;

    @Column(name = "executed_by_person_id")
    private Long executedByPersonId;

    @Column(name = "reason")
    private String reason;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "cancelled_invoice_ids", columnDefinition = "bigint[]")
    private List<Long> cancelledInvoiceIds;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "credit_note_ids", columnDefinition = "bigint[]")
    private List<Long> creditNoteIds;

    public static MonthlyRunCancellationPreview create(Long monthlyInvoiceRunId, Long createdByPersonId, LocalDateTime now, String fingerprint, List<Long> cancellableInvoiceIds,
                                                      int skippedCount) {
        MonthlyRunCancellationPreview preview = new MonthlyRunCancellationPreview();
        preview.monthlyInvoiceRunId = Objects.requireNonNull(monthlyInvoiceRunId, "monthlyInvoiceRunId");
        preview.createdByPersonId = Objects.requireNonNull(createdByPersonId, "createdByPersonId");
        preview.createdAt = now;
        preview.expiresAt = now.plus(VALIDITY);
        preview.fingerprint = Objects.requireNonNull(fingerprint, "fingerprint");
        preview.cancellableInvoiceIds = List.copyOf(cancellableInvoiceIds);
        preview.skippedCount = skippedCount;
        return preview;
    }

    public boolean executed() {
        return executedAt != null;
    }

    public boolean expiredAt(LocalDateTime now) {
        return !now.isBefore(expiresAt);
    }

    public void markExecuted(Long personId, LocalDateTime now, String reason, List<Long> cancelledInvoiceIds, List<Long> creditNoteIds) {
        if (executed()) {
            throw new IllegalStateException("The cancellation preview " + id + " was already executed");
        }
        this.executedAt = now;
        this.executedByPersonId = Objects.requireNonNull(personId, "personId");
        this.reason = Objects.requireNonNull(reason, "reason");
        this.cancelledInvoiceIds = List.copyOf(cancelledInvoiceIds);
        this.creditNoteIds = List.copyOf(creditNoteIds);
    }
}
