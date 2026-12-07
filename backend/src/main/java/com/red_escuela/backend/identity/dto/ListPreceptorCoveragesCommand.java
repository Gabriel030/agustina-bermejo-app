package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.entity.PreceptorCoveragePhase;

public record ListPreceptorCoveragesCommand(PreceptorCoveragePhase phase, Long holderPersonId, Long replacementPersonId) {
}
