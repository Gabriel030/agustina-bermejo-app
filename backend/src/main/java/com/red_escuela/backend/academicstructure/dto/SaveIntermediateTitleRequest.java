package com.red_escuela.backend.academicstructure.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record SaveIntermediateTitleRequest(
        @NotBlank @Size(max = 200) String name,
        @NotNull LocalDate validFrom,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate validTo,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Min(1) Integer minCredits,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 120) @Pattern(regexp = "[^\\r\\n]*") String resolution,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 200) List<@NotNull Long> programSubjectIds) {

    public SaveIntermediateTitleRequest {
        programSubjectIds = programSubjectIds == null ? List.of() : List.copyOf(programSubjectIds);
        name = name == null ? null : name.trim();
        resolution = resolution == null || resolution.isBlank() ? null : resolution.trim();
    }
}
