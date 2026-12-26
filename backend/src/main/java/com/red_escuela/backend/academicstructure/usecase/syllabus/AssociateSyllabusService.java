package com.red_escuela.backend.academicstructure.usecase.syllabus;

import com.red_escuela.backend.academicstructure.dto.SyllabusViewResponse;
import com.red_escuela.backend.academicstructure.service.SyllabusRecorder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class AssociateSyllabusService implements AssociateSyllabusUseCase {

    private final SyllabusRecorder recorder;

    public AssociateSyllabusService(SyllabusRecorder recorder) {
        this.recorder = recorder;
    }

    @Override
    public SyllabusViewResponse associateSyllabus(AssociateSyllabusCommand command) {
        return recorder.associate(command.reference(), command.sourceId());
    }
}
