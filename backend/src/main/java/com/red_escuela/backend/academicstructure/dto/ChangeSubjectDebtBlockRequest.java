package com.red_escuela.backend.academicstructure.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangeSubjectDebtBlockRequest(
        @Valid @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) DebtBlockSettingRequest enrollmentDebtBlock,
        @Valid @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) DebtBlockSettingRequest finalDebtBlock,
        @NotBlank @Size(max = 500) String reason) {
}
