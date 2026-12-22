package com.red_escuela.backend.onboarding.controller;

import com.red_escuela.backend.onboarding.dto.SetupStatusResponse;
import com.red_escuela.backend.onboarding.usecase.setupstatus.GetSetupStatusUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SetupStatusController {

    private final GetSetupStatusUseCase getSetupStatusUseCase;

    public SetupStatusController(GetSetupStatusUseCase getSetupStatusUseCase) {
        this.getSetupStatusUseCase = getSetupStatusUseCase;
    }

    @GetMapping("/onboarding/setup-status")
    @RequiresPermission(code = "onboarding.read_setup_status")
    public SetupStatusResponse getSetupStatus() {
        return getSetupStatusUseCase.getSetupStatus();
    }
}
