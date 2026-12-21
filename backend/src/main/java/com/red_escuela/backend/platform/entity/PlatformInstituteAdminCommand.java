package com.red_escuela.backend.platform.entity;

import com.red_escuela.backend.platform.domain.AdminCommandStatus;
import com.red_escuela.backend.platform.domain.AdminCommandType;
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
@Table(name = "platform_institute_admin_command")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PlatformInstituteAdminCommand {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "institute_id", nullable = false)
    private Long instituteId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private AdminCommandType type;

    @Column(name = "first_name", length = 255)
    private String firstName;

    @Column(name = "last_name", length = 255)
    private String lastName;

    @Column(name = "email", nullable = false, length = 255)
    private String email;

    @Column(name = "document_type", length = 20)
    private String documentType;

    @Column(name = "document_number", length = 50)
    private String documentNumber;

    @Column(name = "requested_by_id", nullable = false)
    private Long requestedById;

    @Column(name = "requested_at", nullable = false)
    private LocalDateTime requestedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 10)
    private AdminCommandStatus status;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "rejection_code", length = 60)
    private String rejectionCode;

    public static PlatformInstituteAdminCommand create(
            Long instituteId, String firstName, String lastName, String email, String documentType, String documentNumber,
            Long requestedById, LocalDateTime requestedAt) {
        PlatformInstituteAdminCommand command = pending(instituteId, AdminCommandType.CREATE, email, requestedById, requestedAt);
        command.firstName = firstName;
        command.lastName = lastName;
        command.documentType = documentType;
        command.documentNumber = documentNumber;
        return command;
    }

    public static PlatformInstituteAdminCommand deactivate(Long instituteId, String email, Long requestedById, LocalDateTime requestedAt) {
        return pending(instituteId, AdminCommandType.DEACTIVATE, email, requestedById, requestedAt);
    }

    public static PlatformInstituteAdminCommand resendAccess(Long instituteId, String email, Long requestedById, LocalDateTime requestedAt) {
        return pending(instituteId, AdminCommandType.RESEND_ACCESS, email, requestedById, requestedAt);
    }

    private static PlatformInstituteAdminCommand pending(
            Long instituteId, AdminCommandType type, String email, Long requestedById, LocalDateTime requestedAt) {
        PlatformInstituteAdminCommand command = new PlatformInstituteAdminCommand();
        command.instituteId = instituteId;
        command.type = type;
        command.email = email;
        command.requestedById = requestedById;
        command.requestedAt = requestedAt;
        command.status = AdminCommandStatus.PENDING;
        return command;
    }

    public void markApplied(LocalDateTime at) {
        this.status = AdminCommandStatus.APPLIED;
        this.resolvedAt = at;
        this.rejectionCode = null;
        this.documentNumber = null;
    }

    public void markRejected(LocalDateTime at, String code) {
        this.status = AdminCommandStatus.REJECTED;
        this.resolvedAt = at;
        this.rejectionCode = code;
        this.documentNumber = null;
    }
}
