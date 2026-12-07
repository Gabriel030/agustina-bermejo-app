package com.red_escuela.backend.identity.usecase.preceptorreplacement;

import com.red_escuela.backend.identity.dto.PreceptorHolderAssignmentsResponse;

public interface ListPreceptorHolderAssignmentsUseCase {
    PreceptorHolderAssignmentsResponse listPreceptorHolderAssignments(Long holderPersonId);
}
