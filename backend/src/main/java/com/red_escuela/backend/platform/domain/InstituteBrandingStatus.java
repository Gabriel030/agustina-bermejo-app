package com.red_escuela.backend.platform.domain;

import com.red_escuela.backend.platform.domain.BrandingImageKind;

import java.time.LocalDateTime;

public record InstituteBrandingStatus(
        BrandingImageKind kind, BrandingRequestState state, BrandingCommandAction action, LocalDateTime requestedAt, LocalDateTime resolvedAt, String rejectionCode) {

    public static InstituteBrandingStatus withoutCommand(BrandingImageKind kind) {
        return new InstituteBrandingStatus(kind, BrandingRequestState.NONE, null, null, null, null);
    }
}
