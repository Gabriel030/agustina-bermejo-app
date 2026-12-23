package com.red_escuela.backend.platform.domain;

import com.red_escuela.backend.platform.domain.BrandingImageKind;

public record RequestInstituteBrandingCommand(Long instituteId, BrandingImageKind kind, BrandingCommandAction action, byte[] content) {
}
