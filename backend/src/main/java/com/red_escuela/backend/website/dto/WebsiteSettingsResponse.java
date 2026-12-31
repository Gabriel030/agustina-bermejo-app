package com.red_escuela.backend.website.dto;

import com.red_escuela.backend.website.domain.WebsiteSettingsData;

import java.util.List;

public record WebsiteSettingsResponse(boolean configured, String siteName, String tagline, String platformUrl,
                                      boolean showPrices, int fewPlacesThreshold, String contactEmail,
                                      String contactPhone, String whatsappNumber, String address,
                                      List<String> officeHours, String instagramUrl, String facebookUrl,
                                      String tiktokUrl, String youtubeUrl, String xUrl) {

    private static final int DEFAULT_FEW_PLACES_THRESHOLD = 5;

    public static WebsiteSettingsResponse of(WebsiteSettingsData data) {
        return new WebsiteSettingsResponse(true, data.siteName(), data.tagline(), data.platformUrl(), data.showPrices(),
                data.fewPlacesThreshold(), data.contactEmail(), data.contactPhone(), data.whatsappNumber(),
                data.address(), data.officeHours(), data.instagramUrl(), data.facebookUrl(), data.tiktokUrl(),
                data.youtubeUrl(), data.xUrl());
    }

    public static WebsiteSettingsResponse notConfigured() {
        return new WebsiteSettingsResponse(false, null, null, null, false, DEFAULT_FEW_PLACES_THRESHOLD, null, null,
                null, null, List.of(), null, null, null, null, null);
    }
}
