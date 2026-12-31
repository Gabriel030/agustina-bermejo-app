package com.red_escuela.backend.website.service;

import com.red_escuela.backend.website.domain.WebsiteSettingsData;
import com.red_escuela.backend.website.entity.WebsiteSettings;
import com.red_escuela.backend.website.repository.WebsiteSettingsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WebsiteSettingsRecorder {

    private final WebsiteSettingsRepository websiteSettingsRepository;

    public WebsiteSettingsRecorder(WebsiteSettingsRepository websiteSettingsRepository) {
        this.websiteSettingsRepository = websiteSettingsRepository;
    }

    @Transactional
    public WebsiteSettingsData recordWebsiteSettings(WebsiteSettingsData data) {
        return websiteSettingsRepository.save(WebsiteSettings.from(data)).toData();
    }
}
