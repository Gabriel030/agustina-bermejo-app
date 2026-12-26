package com.red_escuela.backend.identity.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.red_escuela.backend.identity.domain.InstitutionAppName;

import java.util.List;

public record WebAppManifestResponse(
        String name,
        @JsonProperty("short_name") String shortName,
        String description,
        String lang,
        String dir,
        String id,
        List<String> categories,
        @JsonProperty("start_url") String startUrl,
        String scope,
        String display,
        @JsonProperty("background_color") String backgroundColor,
        @JsonProperty("theme_color") String themeColor,
        List<WebAppManifestIcon> icons) {

    private static final String THEME_COLOR = "#0f172a";
    private static final String BRANDED_ICON_PATH = "/api/institution/branding/ICON";

    public static WebAppManifestResponse of(InstitutionAppName appName, BrandingSummaryResponse branding) {
        return new WebAppManifestResponse(
                appName.name(),
                appName.shortName(),
                "Gestión académica del instituto",
                "es-AR",
                "ltr",
                "/",
                List.of("education", "productivity"),
                "/",
                "/",
                "standalone",
                THEME_COLOR,
                THEME_COLOR,
                branding.icon() ? brandedIcons(branding.version()) : staticIcons());
    }

    private static List<WebAppManifestIcon> staticIcons() {
        return List.of(
                new WebAppManifestIcon("/icons/icon-192.png", "192x192", "image/png", null),
                new WebAppManifestIcon("/icons/icon-512.png", "512x512", "image/png", null),
                new WebAppManifestIcon("/icons/icon-maskable-512.png", "512x512", "image/png", "maskable"));
    }

    private static List<WebAppManifestIcon> brandedIcons(long version) {
        String small = BRANDED_ICON_PATH + "?size=192&v=" + version;
        String large = BRANDED_ICON_PATH + "?size=512&v=" + version;
        return List.of(
                new WebAppManifestIcon(small, "192x192", "image/png", null),
                new WebAppManifestIcon(large, "512x512", "image/png", null),
                new WebAppManifestIcon(large, "512x512", "image/png", "maskable"));
    }
}
