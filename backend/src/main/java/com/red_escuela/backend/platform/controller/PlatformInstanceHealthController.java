package com.red_escuela.backend.platform.controller;

import com.red_escuela.backend.platform.dto.InstanceHealthResponse;
import com.red_escuela.backend.platform.usecase.FindInstanceHealthUseCase;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class PlatformInstanceHealthController {

    private final FindInstanceHealthUseCase findInstanceHealth;

    public PlatformInstanceHealthController(FindInstanceHealthUseCase findInstanceHealth) {
        this.findInstanceHealth = findInstanceHealth;
    }

    @GetMapping("/platform/institutes/{instituteId}/health")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public InstanceHealthResponse findHealth(@PathVariable Long instituteId) {
        return InstanceHealthResponse.of(findInstanceHealth.findInstanceHealth(instituteId));
    }
}
