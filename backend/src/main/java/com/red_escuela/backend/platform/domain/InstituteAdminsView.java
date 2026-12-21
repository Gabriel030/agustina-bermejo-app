package com.red_escuela.backend.platform.domain;

import java.time.LocalDateTime;
import java.util.List;

public record InstituteAdminsView(List<AdminRow> admins, List<CommandRow> commands) {

    public record AdminRow(String email, String fullName, boolean active, LocalDateTime reportedAt) {
    }

    public record CommandRow(
            Long id, AdminCommandType type, String email, String fullName, AdminCommandStatus status,
            LocalDateTime requestedAt, LocalDateTime resolvedAt, String rejectionCode) {
    }
}
