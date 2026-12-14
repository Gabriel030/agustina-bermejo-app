package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectContactListItemResponse;
import com.red_escuela.backend.shared.pagination.PageResponse;

public interface SearchProspectContactsUseCase {

    PageResponse<ProspectContactListItemResponse> search(SearchProspectContactsCommand command);
}
