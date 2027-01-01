package com.red_escuela.backend.website.service;

import com.red_escuela.backend.website.domain.WebsiteSettingsData;
import com.red_escuela.backend.website.entity.WebsiteSettings;
import com.red_escuela.backend.website.repository.WebsiteSettingsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class WebsiteSettingsFinder {

    private final WebsiteSettingsRepository websiteSettingsRepository;

    public WebsiteSettingsFinder(WebsiteSettingsRepository websiteSettingsRepository) {
        this.websiteSettingsRepository = websiteSettingsRepository;
    }

    @Transactional(readOnly = true)
    public Optional<WebsiteSettingsData> findWebsiteSettings() {
        return websiteSettingsRepository.findAll().stream().findFirst().map(WebsiteSettings::toData);
    }
}
