package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.domain.PreceptorCoverageStatus;
import com.red_escuela.backend.identity.events.PreceptorTargetKind;

public record ListUncoveredPreceptorTargetsCommand(PreceptorTargetKind kind, PreceptorCoverageStatus status,
                                                   String search, int page, int size) {
}
