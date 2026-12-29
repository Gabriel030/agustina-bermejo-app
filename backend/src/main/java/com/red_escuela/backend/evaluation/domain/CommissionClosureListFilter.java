package com.red_escuela.backend.evaluation.domain;

import com.red_escuela.backend.evaluation.entity.ClosureStatus;

public record CommissionClosureListFilter(ClosureStatus status, Long termId, String query, CommissionClosureColumnFilter columns,
        CommissionClosureSort sort, boolean descending) {

    public CommissionClosureListFilter(ClosureStatus status, Long termId, String query) {
        this(status, termId, query, CommissionClosureColumnFilter.NONE, null, false);
    }
}
