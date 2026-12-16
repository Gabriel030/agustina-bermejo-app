package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.ReportedModule;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record ReportedModuleRequest(
        @NotBlank @Size(max = 40) String code,
        boolean enabled,
        @Size(max = 10) String mode,
        @PositiveOrZero long version) {

    public ReportedModule toDomain() {
        return new ReportedModule(code, enabled, mode, version);
    }
}
