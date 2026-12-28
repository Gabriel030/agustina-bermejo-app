package com.red_escuela.backend.academicstructure.usecase.syllabus;

import com.red_escuela.backend.academicstructure.dto.SyllabusViewResponse;
import com.red_escuela.backend.academicstructure.service.SyllabusRecorder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class DissociateSyllabusService implements DissociateSyllabusUseCase {

    private final SyllabusRecorder recorder;

    public DissociateSyllabusService(SyllabusRecorder recorder) {
        this.recorder = recorder;
    }

    @Override
    public SyllabusViewResponse dissociateSyllabus(DissociateSyllabusCommand command) {
        return recorder.dissociate(command.reference(), command.copyCurrent());
    }
}
