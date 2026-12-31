package com.red_escuela.backend.website.entity;

import com.red_escuela.backend.website.domain.WebsiteSettingsData;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Entity
@Table(name = "website_settings")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class WebsiteSettings {

    private static final short SINGLE_ROW_ID = 1;
    private static final String LINE_BREAK = "\n";

    @Id
    private Short id;

    @Column(name = "site_name", nullable = false, length = 150)
    private String siteName;

    @Column(length = 300)
    private String tagline;

    @Column(name = "platform_url", nullable = false, length = 300)
    private String platformUrl;

    @Column(name = "show_prices", nullable = false)
    private boolean showPrices;

    @Column(name = "few_places_threshold", nullable = false)
    private int fewPlacesThreshold;

    @Column(name = "contact_email", length = 150)
    private String contactEmail;

    @Column(name = "contact_phone", length = 60)
    private String contactPhone;

    @Column(name = "whatsapp_number", length = 20)
    private String whatsappNumber;

    @Column(length = 300)
    private String address;

    @Column(name = "office_hours", length = 600)
    private String officeHours;

    @Column(name = "instagram_url", length = 300)
    private String instagramUrl;

    @Column(name = "facebook_url", length = 300)
    private String facebookUrl;

    @Column(name = "tiktok_url", length = 300)
    private String tiktokUrl;

    @Column(name = "youtube_url", length = 300)
    private String youtubeUrl;

    @Column(name = "x_url", length = 300)
    private String xUrl;

    public static WebsiteSettings from(WebsiteSettingsData data) {
        return new WebsiteSettings(SINGLE_ROW_ID, data.siteName(), data.tagline(), data.platformUrl(), data.showPrices(),
                data.fewPlacesThreshold(), data.contactEmail(), data.contactPhone(), data.whatsappNumber(),
                data.address(), data.officeHours().isEmpty() ? null : String.join(LINE_BREAK, data.officeHours()),
                data.instagramUrl(), data.facebookUrl(), data.tiktokUrl(), data.youtubeUrl(), data.xUrl());
    }

    public WebsiteSettingsData toData() {
        return new WebsiteSettingsData(siteName, tagline, platformUrl, showPrices, fewPlacesThreshold, contactEmail,
                contactPhone, whatsappNumber, address,
                officeHours == null ? List.of() : List.of(officeHours.split(LINE_BREAK)),
                instagramUrl, facebookUrl, tiktokUrl, youtubeUrl, xUrl);
    }
}
