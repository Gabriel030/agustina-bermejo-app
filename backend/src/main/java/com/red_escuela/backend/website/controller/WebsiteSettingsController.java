package com.red_escuela.backend.website.controller;

import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import com.red_escuela.backend.website.dto.WebsiteSettingsRequest;
import com.red_escuela.backend.website.dto.WebsiteSettingsResponse;
import com.red_escuela.backend.website.usecase.GetWebsiteSettingsUseCase;
import com.red_escuela.backend.website.usecase.UpdateWebsiteSettingsUseCase;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequiresModule(RequiresModule.WEBSITE)
@RestController
@RequestMapping("/website/settings")
public class WebsiteSettingsController {

    private final GetWebsiteSettingsUseCase getWebsiteSettingsUseCase;
    private final UpdateWebsiteSettingsUseCase updateWebsiteSettingsUseCase;

    public WebsiteSettingsController(GetWebsiteSettingsUseCase getWebsiteSettingsUseCase,
                                     UpdateWebsiteSettingsUseCase updateWebsiteSettingsUseCase) {
        this.getWebsiteSettingsUseCase = getWebsiteSettingsUseCase;
        this.updateWebsiteSettingsUseCase = updateWebsiteSettingsUseCase;
    }

    @GetMapping
    @RequiresPermission(code = "website.edit")
    public WebsiteSettingsResponse findWebsiteSettings() {
        return getWebsiteSettingsUseCase.getWebsiteSettings()
                .map(WebsiteSettingsResponse::of)
                .orElseGet(WebsiteSettingsResponse::notConfigured);
    }

    @PutMapping
    @RequiresPermission(code = "website.edit")
    public WebsiteSettingsResponse updateWebsiteSettings(@Valid @RequestBody WebsiteSettingsRequest request) {
        return WebsiteSettingsResponse.of(updateWebsiteSettingsUseCase.updateWebsiteSettings(request.toData()));
    }
}
