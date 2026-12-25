package com.red_escuela.backend.academicstructure.usecase.prerequisite;

import com.red_escuela.backend.academicstructure.dto.PrerequisiteHistoryEntryResponse;
import com.red_escuela.backend.shared.pagination.PageResponse;

public interface ListProgramSubjectPrerequisiteHistoryUseCase {
    PageResponse<PrerequisiteHistoryEntryResponse> listProgramSubjectPrerequisiteHistory(ListPrerequisiteHistoryCommand command);
}
