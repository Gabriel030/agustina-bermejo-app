package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.shared.module.DebtBlockMode;
import com.red_escuela.backend.shared.module.DebtBlockOverride;
import io.swagger.v3.oas.annotations.media.Schema;

public record DebtBlockSettingResponse(DebtBlockMode mode, @Schema(nullable = true) Integer cap) {

    public static DebtBlockSettingResponse from(DebtBlockOverride override) {
        return new DebtBlockSettingResponse(override.mode(), override.cap());
    }
}
