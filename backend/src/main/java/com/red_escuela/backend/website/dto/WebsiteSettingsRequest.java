package com.red_escuela.backend.website.dto;

import com.red_escuela.backend.website.domain.WebsiteSettingsData;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record WebsiteSettingsRequest(
        @NotBlank @Size(max = 150) String siteName,
        @Size(max = 300) String tagline,
        @NotBlank @Size(max = 300) @Pattern(regexp = WebsiteSettingsRequest.WEB_ADDRESS) String platformUrl,
        @NotNull Boolean showPrices,
        @NotNull @Min(0) @Max(1000) Integer fewPlacesThreshold,
        @Email @Size(max = 150) String contactEmail,
        @Size(max = 60) String contactPhone,
        @Size(max = 20) @Pattern(regexp = "^\\d+$") String whatsappNumber,
        @Size(max = 300) String address,
        @Size(max = 5) List<@NotBlank @Size(max = 100) String> officeHours,
        @Size(max = 300) @Pattern(regexp = WebsiteSettingsRequest.WEB_ADDRESS) String instagramUrl,
        @Size(max = 300) @Pattern(regexp = WebsiteSettingsRequest.WEB_ADDRESS) String facebookUrl,
        @Size(max = 300) @Pattern(regexp = WebsiteSettingsRequest.WEB_ADDRESS) String tiktokUrl,
        @Size(max = 300) @Pattern(regexp = WebsiteSettingsRequest.WEB_ADDRESS) String youtubeUrl,
        @Size(max = 300) @Pattern(regexp = WebsiteSettingsRequest.WEB_ADDRESS) String xUrl) {

    static final String WEB_ADDRESS = "^https?://[^\\s/]+(/\\S*)?$";

    public WebsiteSettingsData toData() {
        return new WebsiteSettingsData(siteName.strip(), tagline, platformUrl, showPrices, fewPlacesThreshold,
                contactEmail, contactPhone, whatsappNumber, address,
                officeHours == null ? List.of() : officeHours.stream().map(String::strip).toList(),
                instagramUrl, facebookUrl, tiktokUrl, youtubeUrl, xUrl);
    }
}
