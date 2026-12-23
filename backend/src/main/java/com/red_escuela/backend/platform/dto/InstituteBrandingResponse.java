package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.BrandingImageKind;
import com.red_escuela.backend.platform.domain.BrandingCommandAction;
import com.red_escuela.backend.platform.domain.BrandingRequestState;
import com.red_escuela.backend.platform.domain.InstituteBrandingStatus;
import org.springframework.lang.Nullable;

import java.time.LocalDateTime;
import java.util.List;

public record InstituteBrandingResponse(List<KindResponse> kinds) {

    public record KindResponse(
            BrandingImageKind kind, BrandingRequestState state, @Nullable BrandingCommandAction action, @Nullable LocalDateTime requestedAt,
            @Nullable LocalDateTime resolvedAt, @Nullable String rejectionCode) {
    }

    public static InstituteBrandingResponse of(List<InstituteBrandingStatus> statuses) {
        return new InstituteBrandingResponse(statuses.stream().map(status -> new KindResponse(
                status.kind(), status.state(), status.action(), status.requestedAt(), status.resolvedAt(), status.rejectionCode())).toList());
    }
}
