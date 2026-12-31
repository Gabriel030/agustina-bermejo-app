package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.events.PreceptorTargetKind;

public record StaffSectionLink(PreceptorTargetKind kind, Long targetId, boolean current) {
}
