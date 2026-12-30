package com.red_escuela.backend.platform.controller;

import com.red_escuela.backend.platform.domain.InstituteEnvironment;
import com.red_escuela.backend.platform.dto.PlatformOverviewResponse;
import com.red_escuela.backend.platform.usecase.FindPlatformOverviewUseCase;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class PlatformOverviewController {

    private final FindPlatformOverviewUseCase findPlatformOverview;

    public PlatformOverviewController(FindPlatformOverviewUseCase findPlatformOverview) {
        this.findPlatformOverview = findPlatformOverview;
    }

    @GetMapping("/platform/overview")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public PlatformOverviewResponse findOverview(@RequestParam(defaultValue = "PROD") InstituteEnvironment environment) {
        return PlatformOverviewResponse.of(findPlatformOverview.findPlatformOverview(environment));
    }
}
