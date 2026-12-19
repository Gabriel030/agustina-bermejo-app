package com.red_escuela.backend.billing.mirror.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "mirror_external_payer")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MirrorExternalPayer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "program_enrollment_id")
    private Long programEnrollmentId;

    @Column(name = "reason", nullable = false, length = 500)
    private String reason;

    @Column(name = "marked_at", nullable = false)
    private LocalDateTime markedAt;

    @Column(name = "marked_by_id")
    private Long markedById;

    @Column(name = "ended_at")
    private LocalDateTime endedAt;

    @Column(name = "ended_by_id")
    private Long endedById;

    @Column(name = "end_reason", length = 500)
    private String endReason;

    public static MirrorExternalPayer mark(Long studentId, Long programEnrollmentId, String reason, LocalDateTime markedAt, Long actorPersonId) {
        MirrorExternalPayer payer = new MirrorExternalPayer();
        payer.studentId = studentId;
        payer.programEnrollmentId = programEnrollmentId;
        payer.reason = reason;
        payer.markedAt = markedAt;
        payer.markedById = actorPersonId;
        return payer;
    }

    public boolean isActive() {
        return endedAt == null;
    }

    public void end(String endReason, LocalDateTime endedAt, Long actorPersonId) {
        this.endReason = endReason;
        this.endedAt = endedAt;
        this.endedById = actorPersonId;
    }
}
