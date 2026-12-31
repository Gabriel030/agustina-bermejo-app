package com.red_escuela.backend.website.usecase;

import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.website.domain.WebsiteSettingsData;
import com.red_escuela.backend.website.service.WebsiteSettingsFinder;

import java.util.Optional;

@UseCase
public class GetWebsiteSettingsService implements GetWebsiteSettingsUseCase {

    private final WebsiteSettingsFinder websiteSettingsFinder;

    public GetWebsiteSettingsService(WebsiteSettingsFinder websiteSettingsFinder) {
        this.websiteSettingsFinder = websiteSettingsFinder;
    }

    @Override
    public Optional<WebsiteSettingsData> getWebsiteSettings() {
        return websiteSettingsFinder.findWebsiteSettings();
    }
}
