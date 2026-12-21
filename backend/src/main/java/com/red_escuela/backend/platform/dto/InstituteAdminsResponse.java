package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.AdminCommandStatus;
import com.red_escuela.backend.platform.domain.AdminCommandType;
import com.red_escuela.backend.platform.domain.InstituteAdminsView;
import org.springframework.lang.Nullable;

import java.time.LocalDateTime;
import java.util.List;

public record InstituteAdminsResponse(List<AdminResponse> admins, List<CommandResponse> commands) {

    public record AdminResponse(String email, String fullName, boolean active, LocalDateTime reportedAt) {
    }

    public record CommandResponse(
            Long id, AdminCommandType type, String email, @Nullable String fullName, AdminCommandStatus status,
            LocalDateTime requestedAt, @Nullable LocalDateTime resolvedAt, @Nullable String rejectionCode) {
    }

    public static InstituteAdminsResponse of(InstituteAdminsView view) {
        return new InstituteAdminsResponse(
                view.admins().stream().map(admin -> new AdminResponse(admin.email(), admin.fullName(), admin.active(), admin.reportedAt())).toList(),
                view.commands().stream().map(command -> new CommandResponse(
                        command.id(), command.type(), command.email(), command.fullName(), command.status(),
                        command.requestedAt(), command.resolvedAt(), command.rejectionCode())).toList());
    }
}
