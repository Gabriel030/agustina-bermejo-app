package com.red_escuela.backend.identity.usecase.institution;

import com.red_escuela.backend.identity.dto.InstitutionResponse;
import com.red_escuela.backend.identity.specialist.InstitutionFinder;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListInstitutionsService implements ListInstitutionsUseCase {

    private final InstitutionFinder institutionFinder;

    public ListInstitutionsService(InstitutionFinder institutionFinder) {
        this.institutionFinder = institutionFinder;
    }

    @Override
    public List<InstitutionResponse> list() {
        return institutionFinder.findAll().stream().map(InstitutionResponse::from).toList();
    }
}
