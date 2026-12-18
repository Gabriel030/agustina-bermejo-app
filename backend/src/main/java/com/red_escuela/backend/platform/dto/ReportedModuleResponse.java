package com.red_escuela.backend.platform.dto;

import org.springframework.lang.Nullable;
import com.red_escuela.backend.platform.domain.ReportedModule;

public record ReportedModuleResponse(String code, boolean enabled, @Nullable String mode, long version) {

    public static ReportedModuleResponse of(ReportedModule module) {
        return new ReportedModuleResponse(module.code(), module.enabled(), module.mode(), module.version());
    }
}
