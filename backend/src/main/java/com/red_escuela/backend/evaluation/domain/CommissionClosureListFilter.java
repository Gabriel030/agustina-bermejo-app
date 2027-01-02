package com.red_escuela.backend.evaluation.domain;

import com.red_escuela.backend.evaluation.entity.ClosureStatus;

public record CommissionClosureListFilter(ClosureStatus status, Long termId, String query, CommissionClosureSort sort,
        boolean descending, String commission, String instructor, Integer minStudents, Integer maxStudents) {

    public CommissionClosureListFilter(ClosureStatus status, Long termId, String query) {
        this(status, termId, query, null, false);
    }

    public CommissionClosureListFilter(ClosureStatus status, Long termId, String query, CommissionClosureSort sort,
            boolean descending) {
        this(status, termId, query, sort, descending, null, null, null, null);
    }
}
