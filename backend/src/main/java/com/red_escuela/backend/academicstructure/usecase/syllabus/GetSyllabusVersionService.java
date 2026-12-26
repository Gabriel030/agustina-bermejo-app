package com.red_escuela.backend.academicstructure.usecase.syllabus;

import com.red_escuela.backend.academicstructure.dto.SyllabusVersionResponse;
import com.red_escuela.backend.academicstructure.service.SyllabusReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetSyllabusVersionService implements GetSyllabusVersionUseCase {

    private final SyllabusReader reader;

    public GetSyllabusVersionService(SyllabusReader reader) {
        this.reader = reader;
    }

    @Override
    public SyllabusVersionResponse getSyllabusVersion(GetSyllabusVersionCommand command) {
        return reader.version(command.reference(), command.versionNumber());
    }
}
