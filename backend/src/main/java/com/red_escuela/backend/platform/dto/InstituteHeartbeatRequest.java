package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.InstituteHeartbeat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record InstituteHeartbeatRequest(
        @Size(max = 60) String appVersion,
        @NotNull @Size(max = 50) List<@Valid @NotNull ReportedModuleRequest> modules,
        @Size(max = 50) List<@Valid @NotNull FeatureChangeOutcomeRequest> results,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 100) List<@Valid @NotNull ReportedAdminRequest> admins,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 50) List<@Valid @NotNull AdminCommandOutcomeRequest> adminResults) {

    public InstituteHeartbeat toDomain() {
        return new InstituteHeartbeat(
                appVersion,
                modules.stream().map(ReportedModuleRequest::toDomain).toList(),
                results == null ? List.of() : results.stream().map(FeatureChangeOutcomeRequest::toDomain).toList(),
                admins == null ? List.of() : admins.stream().map(ReportedAdminRequest::toDomain).toList(),
                adminResults == null ? List.of() : adminResults.stream().map(AdminCommandOutcomeRequest::toDomain).toList());
    }
}
