package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.domain.InstitutionAppName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WebAppManifestResponseTest {

    private static final InstitutionAppName APP_NAME = InstitutionAppName.of("Agustina Bermejo");

    @Test
    void withoutIconTheStaticIconsAreKept() {
        WebAppManifestResponse manifest = WebAppManifestResponse.of(APP_NAME, new BrandingSummaryResponse(true, false, false, 7L));

        assertThat(manifest.icons()).containsExactly(
                new WebAppManifestIcon("/icons/icon-192.png", "192x192", "image/png", null),
                new WebAppManifestIcon("/icons/icon-512.png", "512x512", "image/png", null),
                new WebAppManifestIcon("/icons/icon-maskable-512.png", "512x512", "image/png", "maskable"));
    }

    @Test
    void withIconTheIconsPointToTheBrandingEndpointVersioned() {
        WebAppManifestResponse manifest = WebAppManifestResponse.of(APP_NAME, new BrandingSummaryResponse(false, false, true, 1700L));

        assertThat(manifest.icons()).containsExactly(
                new WebAppManifestIcon("/api/institution/branding/ICON?size=192&v=1700", "192x192", "image/png", null),
                new WebAppManifestIcon("/api/institution/branding/ICON?size=512&v=1700", "512x512", "image/png", null),
                new WebAppManifestIcon("/api/institution/branding/ICON?size=512&v=1700", "512x512", "image/png", "maskable"));
    }

    @Test
    void namesAndInstallFieldsMatchTheStaticManifest() {
        WebAppManifestResponse manifest = WebAppManifestResponse.of(APP_NAME, new BrandingSummaryResponse(false, false, false, 0L));

        assertThat(manifest.name()).isEqualTo("Agustina Bermejo");
        assertThat(manifest.shortName()).isEqualTo("Agustina B.");
        assertThat(manifest.description()).isEqualTo("Gestión académica del instituto");
        assertThat(manifest.lang()).isEqualTo("es-AR");
        assertThat(manifest.dir()).isEqualTo("ltr");
        assertThat(manifest.id()).isEqualTo("/");
        assertThat(manifest.categories()).containsExactly("education", "productivity");
        assertThat(manifest.startUrl()).isEqualTo("/");
        assertThat(manifest.scope()).isEqualTo("/");
        assertThat(manifest.display()).isEqualTo("standalone");
        assertThat(manifest.backgroundColor()).isEqualTo("#0f172a");
        assertThat(manifest.themeColor()).isEqualTo("#0f172a");
    }
}
