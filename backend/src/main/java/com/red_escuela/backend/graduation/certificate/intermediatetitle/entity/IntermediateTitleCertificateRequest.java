package com.red_escuela.backend.graduation.certificate.intermediatetitle.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "intermediate_title_certificate_request")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IntermediateTitleCertificateRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @Column(name = "student_id", nullable = false, updatable = false)
    private Long studentId;

    @Column(name = "program_enrollment_id", nullable = false, updatable = false)
    private Long programEnrollmentId;

    @Column(name = "intermediate_title_id", nullable = false, updatable = false)
    private Long intermediateTitleId;

    @Column(name = "holder_full_name", nullable = false, length = 200, updatable = false)
    private String holderFullName;

    @Column(name = "title_name", nullable = false, length = 200, updatable = false)
    private String titleName;

    @Column(name = "requested_by_id", nullable = false, updatable = false)
    private Long requestedById;

    @Column(name = "requested_at", nullable = false, updatable = false)
    private LocalDateTime requestedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 20, updatable = false)
    private IntermediateTitleCertificateRequestChannel channel;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private IntermediateTitleCertificateRequestStatus status;

    @Column(name = "partial_transcript_requested", nullable = false, updatable = false)
    private boolean partialTranscriptRequested;

    @Column(name = "certificate_id")
    private Long certificateId;

    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    @Column(name = "resolved_by_id")
    private Long resolvedById;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    public static IntermediateTitleCertificateRequest open(Long studentId, Long programEnrollmentId, Long intermediateTitleId,
                                                           String holderFullName, String titleName, Long requestedById,
                                                           LocalDateTime requestedAt, IntermediateTitleCertificateRequestChannel channel,
                                                           boolean partialTranscriptRequested) {
        return IntermediateTitleCertificateRequest.builder()
                .studentId(studentId)
                .programEnrollmentId(programEnrollmentId)
                .intermediateTitleId(intermediateTitleId)
                .holderFullName(holderFullName)
                .titleName(titleName)
                .requestedById(requestedById)
                .requestedAt(requestedAt)
                .channel(channel)
                .partialTranscriptRequested(partialTranscriptRequested)
                .status(IntermediateTitleCertificateRequestStatus.PENDING)
                .build();
    }

    public boolean isPending() {
        return status == IntermediateTitleCertificateRequestStatus.PENDING;
    }

    public void approve(Long newCertificateId, Long resolvedById, LocalDateTime resolvedAt) {
        this.status = IntermediateTitleCertificateRequestStatus.APPROVED;
        this.certificateId = newCertificateId;
        this.resolvedById = resolvedById;
        this.resolvedAt = resolvedAt;
    }

    public void reject(String reason, Long resolvedById, LocalDateTime resolvedAt) {
        this.status = IntermediateTitleCertificateRequestStatus.REJECTED;
        this.rejectionReason = reason;
        this.resolvedById = resolvedById;
        this.resolvedAt = resolvedAt;
    }
}
