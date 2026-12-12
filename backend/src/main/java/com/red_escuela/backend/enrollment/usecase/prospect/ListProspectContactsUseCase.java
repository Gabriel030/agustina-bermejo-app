package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectContactResponse;
import com.red_escuela.backend.shared.pagination.PageResponse;

public interface ListProspectContactsUseCase {

    PageResponse<ProspectContactResponse> list(ListProspectActivityCommand command);
}
