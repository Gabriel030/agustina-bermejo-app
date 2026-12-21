package com.red_escuela.backend.identity.usecase.institution;

import com.red_escuela.backend.identity.domain.BrandingKind;
import com.red_escuela.backend.identity.specialist.InstitutionBrandingStore;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RemoveBrandingService implements RemoveBrandingUseCase {

    private final InstitutionBrandingStore store;

    public RemoveBrandingService(InstitutionBrandingStore store) {
        this.store = store;
    }

    @Override
    public void remove(BrandingKind kind) {
        store.remove(kind);
    }
}
