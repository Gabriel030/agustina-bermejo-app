package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.DesiredFeatureChange;

public record DesiredFeatureChangeResponse(Long changeId, String code, boolean enabled, String reason) {

    public static DesiredFeatureChangeResponse of(DesiredFeatureChange change) {
        return new DesiredFeatureChangeResponse(change.changeId(), change.code(), change.enabled(), change.reason());
    }
}
