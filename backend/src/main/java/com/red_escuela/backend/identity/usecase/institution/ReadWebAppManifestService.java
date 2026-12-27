package com.red_escuela.backend.identity.usecase.institution;

import com.red_escuela.backend.identity.domain.InstitutionAppName;
import com.red_escuela.backend.identity.dto.WebAppManifestResponse;
import com.red_escuela.backend.identity.specialist.InstitutionBrandingStore;
import com.red_escuela.backend.shared.UseCase;
import org.springframework.beans.factory.annotation.Value;

@UseCase
public class ReadWebAppManifestService implements ReadWebAppManifestUseCase {

    private final InstitutionBrandingStore store;
    private final InstitutionAppName appName;

    public ReadWebAppManifestService(InstitutionBrandingStore store, @Value("${app.institution.name:}") String institutionName) {
        this.store = store;
        this.appName = InstitutionAppName.of(institutionName);
    }

    @Override
    public WebAppManifestResponse read() {
        return WebAppManifestResponse.of(appName, store.summary());
    }
}
