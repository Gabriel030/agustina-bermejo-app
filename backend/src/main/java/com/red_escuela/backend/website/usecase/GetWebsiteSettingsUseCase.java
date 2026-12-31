package com.red_escuela.backend.website.usecase;

import com.red_escuela.backend.website.domain.WebsiteSettingsData;

import java.util.Optional;

public interface GetWebsiteSettingsUseCase {

    Optional<WebsiteSettingsData> getWebsiteSettings();
}
