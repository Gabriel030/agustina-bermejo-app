package com.red_escuela.backend.website.usecase;

import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.website.domain.WebsiteSettingsData;
import com.red_escuela.backend.website.service.WebsiteSettingsRecorder;

@UseCase
public class UpdateWebsiteSettingsService implements UpdateWebsiteSettingsUseCase {

    private final WebsiteSettingsRecorder websiteSettingsRecorder;

    public UpdateWebsiteSettingsService(WebsiteSettingsRecorder websiteSettingsRecorder) {
        this.websiteSettingsRecorder = websiteSettingsRecorder;
    }

    @Override
    public WebsiteSettingsData updateWebsiteSettings(WebsiteSettingsData data) {
        return websiteSettingsRecorder.recordWebsiteSettings(data);
    }
}
