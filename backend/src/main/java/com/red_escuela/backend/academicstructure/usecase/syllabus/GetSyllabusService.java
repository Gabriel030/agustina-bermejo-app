package com.red_escuela.backend.academicstructure.usecase.syllabus;

import com.red_escuela.backend.academicstructure.domain.SyllabusOwnerReference;
import com.red_escuela.backend.academicstructure.dto.SyllabusViewResponse;
import com.red_escuela.backend.academicstructure.service.SyllabusReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetSyllabusService implements GetSyllabusUseCase {

    private final SyllabusReader reader;

    public GetSyllabusService(SyllabusReader reader) {
        this.reader = reader;
    }

    @Override
    public SyllabusViewResponse getSyllabus(SyllabusOwnerReference reference) {
        return reader.view(reference);
    }
}
