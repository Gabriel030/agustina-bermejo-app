package com.red_escuela.backend.platform.domain;

import com.red_escuela.backend.platform.model.FeatureCode;

public record RequestInstituteFeatureChangeCommand(Long instituteId, FeatureCode code, boolean enabled, String reason) {
}
