package com.red_escuela.backend.evaluation.usecase.teachersections;

import com.red_escuela.backend.evaluation.dto.TeacherHistorySectionsPageResponse;
import com.red_escuela.backend.evaluation.specialist.TeacherSectionsReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListTeacherHistorySectionsService implements ListTeacherHistorySectionsUseCase {

    private final TeacherSectionsReader sectionsReader;

    public ListTeacherHistorySectionsService(TeacherSectionsReader sectionsReader) {
        this.sectionsReader = sectionsReader;
    }

    @Override
    public TeacherHistorySectionsPageResponse list(ListTeacherHistorySectionsCommand command) {
        return sectionsReader.readHistory(command.instructorId(), command.query(), command.page(), command.size());
    }
}
