package com.red_escuela.backend.academicstructure.domain.prerequisite;

import com.red_escuela.backend.academicstructure.domain.CurricularTerm;

public record CurricularSlot(Integer year, CurricularTerm term) {

    public boolean isPlaced() {
        return year != null && term != null;
    }

    public boolean endsBeforeStartOf(CurricularSlot other) {
        return end() < other.start();
    }

    private int start() {
        return (year - 1) * 2 + (term == CurricularTerm.SECOND ? 2 : 1);
    }

    private int end() {
        return (year - 1) * 2 + (term == CurricularTerm.FIRST ? 1 : 2);
    }
}
