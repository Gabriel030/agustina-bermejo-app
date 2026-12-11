package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.InstituteHeartbeat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record InstituteHeartbeatRequest(
        @Size(max = 60) String appVersion,
        @NotNull @Size(max = 50) List<@Valid @NotNull ReportedModuleRequest> modules,
        @Size(max = 50) List<@Valid @NotNull FeatureChangeOutcomeRequest> results) {

    public InstituteHeartbeat toDomain() {
        return new InstituteHeartbeat(
                appVersion,
                modules.stream().map(ReportedModuleRequest::toDomain).toList(),
                results == null ? List.of() : results.stream().map(FeatureChangeOutcomeRequest::toDomain).toList());
    }
}
