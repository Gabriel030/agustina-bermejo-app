package com.red_escuela.backend.website.domain;

import java.util.List;

public record WebsiteSettingsData(String siteName, String tagline, String platformUrl, boolean showPrices,
                                  int fewPlacesThreshold, String contactEmail, String contactPhone,
                                  String whatsappNumber, String address, List<String> officeHours,
                                  String instagramUrl, String facebookUrl, String tiktokUrl, String youtubeUrl,
                                  String xUrl) {
}
