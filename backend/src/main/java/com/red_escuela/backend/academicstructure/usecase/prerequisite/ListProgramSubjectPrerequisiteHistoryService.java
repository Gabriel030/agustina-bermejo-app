package com.red_escuela.backend.academicstructure.usecase.prerequisite;

import com.red_escuela.backend.academicstructure.dto.PrerequisiteHistoryEntryResponse;
import com.red_escuela.backend.shared.pagination.PageResponse;
import com.red_escuela.backend.academicstructure.service.PrerequisiteHistoryReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListProgramSubjectPrerequisiteHistoryService implements ListProgramSubjectPrerequisiteHistoryUseCase {

    private final PrerequisiteHistoryReader historyReader;

    public ListProgramSubjectPrerequisiteHistoryService(PrerequisiteHistoryReader historyReader) {
        this.historyReader = historyReader;
    }

    @Override
    public PageResponse<PrerequisiteHistoryEntryResponse> listProgramSubjectPrerequisiteHistory(ListPrerequisiteHistoryCommand command) {
        return historyReader.listByProgramSubject(command.id(), command.page(), command.size());
    }
}
