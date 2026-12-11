package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.entity.ProspectSource;
import com.red_escuela.backend.enrollment.entity.ProspectStage;

public record ProspectListFilter(ProspectStage stage, ProspectSource source, Long assignedPersonId) {

    public static ProspectListFilter none() {
        return new ProspectListFilter(null, null, null);
    }

    public boolean isEmpty() {
        return stage == null && source == null && assignedPersonId == null;
    }
}
