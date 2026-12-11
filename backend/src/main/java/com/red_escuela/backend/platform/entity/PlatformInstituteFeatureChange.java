package com.red_escuela.backend.platform.entity;

import com.red_escuela.backend.platform.domain.InstituteFeatureChangeStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "platform_institute_feature_change")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PlatformInstituteFeatureChange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "institute_id", nullable = false)
    private Long instituteId;

    @Column(name = "code", nullable = false, length = 40)
    private String code;

    @Column(name = "enabled", nullable = false)
    private boolean enabled;

    @Column(name = "reason", nullable = false, length = 500)
    private String reason;

    @Column(name = "requested_by_id", nullable = false)
    private Long requestedById;

    @Column(name = "requested_at", nullable = false)
    private LocalDateTime requestedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 10)
    private InstituteFeatureChangeStatus status;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "rejection_code", length = 60)
    private String rejectionCode;

    public static PlatformInstituteFeatureChange request(
            Long instituteId, String code, boolean enabled, String reason, Long requestedById, LocalDateTime requestedAt) {
        PlatformInstituteFeatureChange change = new PlatformInstituteFeatureChange();
        change.instituteId = instituteId;
        change.code = code;
        change.enabled = enabled;
        change.reason = reason;
        change.requestedById = requestedById;
        change.requestedAt = requestedAt;
        change.status = InstituteFeatureChangeStatus.PENDING;
        return change;
    }

    public void markApplied(LocalDateTime at) {
        resolve(InstituteFeatureChangeStatus.APPLIED, at, null);
    }

    public void markRejected(LocalDateTime at, String code) {
        resolve(InstituteFeatureChangeStatus.REJECTED, at, code);
    }

    public void supersede(LocalDateTime at) {
        resolve(InstituteFeatureChangeStatus.SUPERSEDED, at, null);
    }

    private void resolve(InstituteFeatureChangeStatus newStatus, LocalDateTime at, String newRejectionCode) {
        this.status = newStatus;
        this.resolvedAt = at;
        this.rejectionCode = newRejectionCode;
    }
}
