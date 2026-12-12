package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.ReportedModule;

public record ReportedModuleResponse(String code, boolean enabled, String mode, long version) {

    public static ReportedModuleResponse of(ReportedModule module) {
        return new ReportedModuleResponse(module.code(), module.enabled(), module.mode(), module.version());
    }
}
