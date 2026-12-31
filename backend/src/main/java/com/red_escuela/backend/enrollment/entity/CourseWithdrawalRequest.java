package com.red_escuela.backend.enrollment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "course_withdrawal_request")
public class CourseWithdrawalRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_enrollment_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private CourseEnrollment courseEnrollment;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private CourseWithdrawalRequestStatus status;

    @Column(name = "reason")
    private String reason;

    @Column(name = "requested_at", nullable = false)
    private LocalDateTime requestedAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "resolved_by_person_id")
    private Long resolvedByPersonId;

    @Column(name = "rejection_reason")
    private String rejectionReason;

    protected CourseWithdrawalRequest() {
    }

    public static CourseWithdrawalRequest pending(CourseEnrollment courseEnrollment, String reason, LocalDateTime requestedAt) {
        CourseWithdrawalRequest request = new CourseWithdrawalRequest();
        request.courseEnrollment = courseEnrollment;
        request.status = CourseWithdrawalRequestStatus.PENDING;
        request.reason = reason == null || reason.isBlank() ? null : reason.strip();
        request.requestedAt = requestedAt;
        return request;
    }

    public void confirm(Long personId, LocalDateTime moment) {
        resolve(CourseWithdrawalRequestStatus.CONFIRMED, personId, moment);
    }

    public void reject(String rejection, Long personId, LocalDateTime moment) {
        resolve(CourseWithdrawalRequestStatus.REJECTED, personId, moment);
        this.rejectionReason = rejection.strip();
    }

    public void cancel(LocalDateTime moment) {
        resolve(CourseWithdrawalRequestStatus.CANCELLED, null, moment);
    }

    public boolean isPending() {
        return status == CourseWithdrawalRequestStatus.PENDING;
    }

    private void resolve(CourseWithdrawalRequestStatus outcome, Long personId, LocalDateTime moment) {
        this.status = outcome;
        this.resolvedByPersonId = personId;
        this.resolvedAt = moment;
    }
}
