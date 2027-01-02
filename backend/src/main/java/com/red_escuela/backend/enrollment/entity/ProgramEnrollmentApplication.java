package com.red_escuela.backend.enrollment.entity;
import com.red_escuela.backend.shared.time.ApplicationTime;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;

import com.red_escuela.backend.enrollment.exception.InvalidProgramEnrollmentApplicationStateException;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.academicstructure.entity.Program;

@Getter
@Setter
@Entity
@Table(name = "program_enrollment_application")
public class ProgramEnrollmentApplication {
    @Id
    @Column(name = "id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(name = "version")
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "program_id", nullable = false)
    private Program program;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "program_cohort_id")
    private ProgramCohort programCohort;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ProgramEnrollmentApplicationStatus status;

    @Column(name = "requested_at", nullable = false)
    private LocalDateTime requestedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decided_by_id")
    private Person decidedBy;

    @Column(name = "decided_at")
    private LocalDateTime decidedAt;

    @Column(name = "rejection_reason")
    private String rejectionReason;

    @Column(name = "admission_invoice_id")
    private Long admissionInvoiceId;

    @Column(name = "enrollment_failure_notified_at")
    private LocalDateTime enrollmentFailureNotifiedAt;

    @Column(name = "expired_at")
    private LocalDateTime expiredAt;

    @Column(name = "decision_idempotency_key", length = 100)
    private String decisionIdempotencyKey;

    public void recordDecisionKey(String idempotencyKey) {
        this.decisionIdempotencyKey = idempotencyKey;
    }

    public boolean wasDecidedWithKey(String idempotencyKey) {
        return idempotencyKey != null && idempotencyKey.equals(decisionIdempotencyKey);
    }

    public boolean expireIfPending(LocalDateTime cutoff) {
        if (status != ProgramEnrollmentApplicationStatus.PENDING || !requestedAt.isBefore(cutoff)) {
            return false;
        }
        this.status = ProgramEnrollmentApplicationStatus.EXPIRED;
        this.expiredAt = ApplicationTime.now();
        return true;
    }

    public boolean expireIfApproved() {
        if (status != ProgramEnrollmentApplicationStatus.APPROVED) {
            return false;
        }
        this.status = ProgramEnrollmentApplicationStatus.EXPIRED;
        this.expiredAt = ApplicationTime.now();
        return true;
    }

    public boolean reopenIfExpired(Long admissionInvoiceId) {
        if (status != ProgramEnrollmentApplicationStatus.EXPIRED) {
            return false;
        }
        this.status = ProgramEnrollmentApplicationStatus.APPROVED;
        this.expiredAt = null;
        this.admissionInvoiceId = admissionInvoiceId;
        return true;
    }

    public void markEnrollmentFailureNotified() {
        this.enrollmentFailureNotifiedAt = ApplicationTime.now();
    }

    public void approve(Person decidedBy, Long admissionInvoiceId) {
        requirePending();
        this.status = ProgramEnrollmentApplicationStatus.APPROVED;
        this.decidedBy = decidedBy;
        this.decidedAt = ApplicationTime.now();
        this.admissionInvoiceId = admissionInvoiceId;
    }

    public void reject(Person decidedBy, String reason) {
        requirePending();
        this.status = ProgramEnrollmentApplicationStatus.REJECTED;
        this.decidedBy = decidedBy;
        this.decidedAt = ApplicationTime.now();
        this.rejectionReason = reason;
    }

    public void requirePending() {
        if (status != ProgramEnrollmentApplicationStatus.PENDING) {
            throw new InvalidProgramEnrollmentApplicationStateException(id, status);
        }
    }
}
