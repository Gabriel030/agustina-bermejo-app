package com.red_escuela.backend.identity.usecase.institution;

import com.red_escuela.backend.identity.domain.BrandingKind;

public interface RemoveBrandingUseCase {

    void remove(BrandingKind kind);
}
