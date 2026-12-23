package com.red_escuela.backend.platform.entity;

import com.red_escuela.backend.platform.domain.BrandingImageKind;
import com.red_escuela.backend.platform.domain.BrandingCommandAction;
import com.red_escuela.backend.platform.domain.BrandingCommandStatus;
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
@Table(name = "platform_institute_branding_command")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PlatformInstituteBrandingCommand {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "institute_id", nullable = false)
    private Long instituteId;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false, length = 10)
    private BrandingImageKind kind;

    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false, length = 10)
    private BrandingCommandAction action;

    @Column(name = "content_type", length = 40)
    private String contentType;

    @Column(name = "content")
    private byte[] content;

    @Column(name = "requested_by_id", nullable = false)
    private Long requestedById;

    @Column(name = "requested_at", nullable = false)
    private LocalDateTime requestedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 10)
    private BrandingCommandStatus status;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "rejection_code", length = 60)
    private String rejectionCode;

    public static PlatformInstituteBrandingCommand set(
            Long instituteId, BrandingImageKind kind, String contentType, byte[] content, Long requestedById, LocalDateTime requestedAt) {
        PlatformInstituteBrandingCommand command = pending(instituteId, kind, BrandingCommandAction.SET, requestedById, requestedAt);
        command.contentType = contentType;
        command.content = content;
        return command;
    }

    public static PlatformInstituteBrandingCommand remove(Long instituteId, BrandingImageKind kind, Long requestedById, LocalDateTime requestedAt) {
        return pending(instituteId, kind, BrandingCommandAction.REMOVE, requestedById, requestedAt);
    }

    private static PlatformInstituteBrandingCommand pending(
            Long instituteId, BrandingImageKind kind, BrandingCommandAction action, Long requestedById, LocalDateTime requestedAt) {
        PlatformInstituteBrandingCommand command = new PlatformInstituteBrandingCommand();
        command.instituteId = instituteId;
        command.kind = kind;
        command.action = action;
        command.requestedById = requestedById;
        command.requestedAt = requestedAt;
        command.status = BrandingCommandStatus.PENDING;
        return command;
    }

    public void markApplied(LocalDateTime at) {
        this.status = BrandingCommandStatus.APPLIED;
        this.resolvedAt = at;
        this.rejectionCode = null;
        this.content = null;
    }

    public void markRejected(LocalDateTime at, String code) {
        this.status = BrandingCommandStatus.REJECTED;
        this.resolvedAt = at;
        this.rejectionCode = code;
        this.content = null;
    }
}
