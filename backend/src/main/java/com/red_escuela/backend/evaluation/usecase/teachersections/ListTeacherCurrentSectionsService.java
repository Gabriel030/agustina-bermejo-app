package com.red_escuela.backend.evaluation.usecase.teachersections;

import com.red_escuela.backend.evaluation.dto.TeacherCurrentSectionsPageResponse;
import com.red_escuela.backend.evaluation.specialist.TeacherSectionsReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListTeacherCurrentSectionsService implements ListTeacherCurrentSectionsUseCase {

    private final TeacherSectionsReader sectionsReader;

    public ListTeacherCurrentSectionsService(TeacherSectionsReader sectionsReader) {
        this.sectionsReader = sectionsReader;
    }

    @Override
    public TeacherCurrentSectionsPageResponse list(ListTeacherCurrentSectionsCommand command) {
        return sectionsReader.readCurrent(command.instructorId(), command.filter(), command.page(), command.size());
    }
}
