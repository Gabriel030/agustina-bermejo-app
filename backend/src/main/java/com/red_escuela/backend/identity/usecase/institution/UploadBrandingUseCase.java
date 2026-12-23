package com.red_escuela.backend.identity.usecase.institution;

import com.red_escuela.backend.identity.policy.BrandingKind;

public interface UploadBrandingUseCase {

    void upload(BrandingKind kind, byte[] content);
}
