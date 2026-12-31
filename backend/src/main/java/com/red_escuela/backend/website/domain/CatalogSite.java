package com.red_escuela.backend.website.domain;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.stream.Stream;

public record CatalogSite(String name, @Schema(nullable = true) String tagline, String platformUrl, CatalogContact contact) {

    public static CatalogSite of(WebsiteSettingsData settings) {
        List<CatalogSocialNetwork> social = Stream.of(
                        new CatalogSocialNetwork("instagram", settings.instagramUrl()),
                        new CatalogSocialNetwork("facebook", settings.facebookUrl()),
                        new CatalogSocialNetwork("tiktok", settings.tiktokUrl()),
                        new CatalogSocialNetwork("youtube", settings.youtubeUrl()),
                        new CatalogSocialNetwork("x", settings.xUrl()))
                .filter(network -> network.url() != null && !network.url().isBlank())
                .toList();
        return new CatalogSite(settings.siteName(), settings.tagline(), settings.platformUrl(),
                new CatalogContact(settings.address(), settings.contactPhone(), settings.contactEmail(),
                        settings.whatsappNumber(), settings.officeHours(), social));
    }
}
