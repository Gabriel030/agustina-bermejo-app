package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.InstituteHeartbeat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Optional;

public record InstituteHeartbeatRequest(
        @Size(max = 60) String appVersion,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Min(10) @Max(3600) Integer intervalSeconds,
        @NotNull @Size(max = 50) List<@Valid @NotNull ReportedModuleRequest> modules,
        @Size(max = 50) List<@Valid @NotNull FeatureChangeOutcomeRequest> results,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 100) List<@Valid @NotNull ReportedAdminRequest> admins,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 50) List<@Valid @NotNull AdminCommandOutcomeRequest> adminResults,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 50) List<@Valid @NotNull BrandingCommandOutcomeRequest> brandingOutcomes,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Valid InstanceMetricsReportRequest metrics) {

    public InstituteHeartbeat toDomain() {
        return new InstituteHeartbeat(
                appVersion,
                modules.stream().map(ReportedModuleRequest::toDomain).toList(),
                results == null ? List.of() : results.stream().map(FeatureChangeOutcomeRequest::toDomain).toList(),
                admins == null ? List.of() : admins.stream().map(ReportedAdminRequest::toDomain).toList(),
                adminResults == null ? List.of() : adminResults.stream().map(AdminCommandOutcomeRequest::toDomain).toList(),
                brandingOutcomes == null ? List.of() : brandingOutcomes.stream().map(BrandingCommandOutcomeRequest::toDomain).toList(),
                intervalSeconds,
                Optional.ofNullable(metrics).map(InstanceMetricsReportRequest::toDomain).orElse(null));
    }
}
