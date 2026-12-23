package com.red_escuela.backend.identity.usecase.institution;

import com.red_escuela.backend.identity.domain.BrandedImage;
import com.red_escuela.backend.identity.policy.BrandingKind;
import com.red_escuela.backend.identity.dto.BrandingSummaryResponse;

public interface ReadBrandingUseCase {

    BrandingSummaryResponse summary();

    BrandedImage read(BrandingKind kind, Integer size);
}
