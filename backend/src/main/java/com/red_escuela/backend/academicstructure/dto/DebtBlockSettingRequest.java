package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.shared.module.DebtBlockMode;
import com.red_escuela.backend.shared.module.DebtBlockOverride;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record DebtBlockSettingRequest(
        @NotNull DebtBlockMode mode,
        @PositiveOrZero @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer cap) {

    public DebtBlockOverride toOverride() {
        return new DebtBlockOverride(mode, cap);
    }
}
