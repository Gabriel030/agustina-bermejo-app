package com.red_escuela.backend.identity.usecase.institution;

import com.red_escuela.backend.identity.domain.BrandingKind;
import com.red_escuela.backend.identity.specialist.InstitutionBrandingStore;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class UploadBrandingService implements UploadBrandingUseCase {

    private final InstitutionBrandingStore store;

    public UploadBrandingService(InstitutionBrandingStore store) {
        this.store = store;
    }

    @Override
    public void upload(BrandingKind kind, byte[] content) {
        store.save(kind, content);
    }
}
