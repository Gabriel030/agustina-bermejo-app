package com.red_escuela.backend.identity.usecase.institution;

import com.red_escuela.backend.identity.dto.InstitutionResponse;

import java.util.List;

public interface ListInstitutionsUseCase {
    List<InstitutionResponse> list();
}
