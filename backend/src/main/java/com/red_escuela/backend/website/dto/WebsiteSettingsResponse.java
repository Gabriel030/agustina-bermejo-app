package com.red_escuela.backend.website.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.website.domain.WebsiteSettingsData;

import java.util.List;

public record WebsiteSettingsResponse(boolean configured, @Schema(nullable = true) String siteName, @Schema(nullable = true) String tagline, @Schema(nullable = true) String platformUrl,
                                      boolean showPrices, int fewPlacesThreshold, @Schema(nullable = true) String contactEmail,
                                      @Schema(nullable = true) String contactPhone, @Schema(nullable = true) String whatsappNumber, @Schema(nullable = true) String address,
                                      List<String> officeHours, @Schema(nullable = true) String instagramUrl, @Schema(nullable = true) String facebookUrl,
                                      @Schema(nullable = true) String tiktokUrl, @Schema(nullable = true) String youtubeUrl, @Schema(nullable = true) String xUrl) {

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
