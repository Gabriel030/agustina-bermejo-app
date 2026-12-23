package com.red_escuela.backend.identity.usecase.institution;

import com.red_escuela.backend.identity.domain.BrandedImage;
import com.red_escuela.backend.identity.policy.BrandingKind;
import com.red_escuela.backend.identity.dto.BrandingSummaryResponse;
import com.red_escuela.backend.identity.specialist.InstitutionBrandingStore;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ReadBrandingService implements ReadBrandingUseCase {

    private final InstitutionBrandingStore store;

    public ReadBrandingService(InstitutionBrandingStore store) {
        this.store = store;
    }

    @Override
    public BrandingSummaryResponse summary() {
        return store.summary();
    }

    @Override
    public BrandedImage read(BrandingKind kind, Integer size) {
        return store.read(kind, size);
    }
}
