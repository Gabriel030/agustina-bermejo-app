package com.red_escuela.backend.identity.usecase.preceptorreplacement;

import com.red_escuela.backend.identity.dto.PreceptorHolderAssignmentsResponse;
import com.red_escuela.backend.identity.specialist.PreceptorHolderAssignmentsReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListPreceptorHolderAssignmentsService implements ListPreceptorHolderAssignmentsUseCase {
    private final PreceptorHolderAssignmentsReader preceptorHolderAssignmentsReader;

    public ListPreceptorHolderAssignmentsService(PreceptorHolderAssignmentsReader preceptorHolderAssignmentsReader) {
        this.preceptorHolderAssignmentsReader = preceptorHolderAssignmentsReader;
    }

    @Override
    public PreceptorHolderAssignmentsResponse listPreceptorHolderAssignments(Long holderPersonId) {
        return preceptorHolderAssignmentsReader.read(holderPersonId);
    }
}
