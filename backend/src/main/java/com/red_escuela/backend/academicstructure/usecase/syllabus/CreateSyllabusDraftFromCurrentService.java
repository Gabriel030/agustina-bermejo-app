package com.red_escuela.backend.academicstructure.usecase.syllabus;

import com.red_escuela.backend.academicstructure.domain.SyllabusOwnerReference;
import com.red_escuela.backend.academicstructure.dto.SyllabusVersionResponse;
import com.red_escuela.backend.academicstructure.service.SyllabusRecorder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CreateSyllabusDraftFromCurrentService implements CreateSyllabusDraftFromCurrentUseCase {

    private final SyllabusRecorder recorder;

    public CreateSyllabusDraftFromCurrentService(SyllabusRecorder recorder) {
        this.recorder = recorder;
    }

    @Override
    public SyllabusVersionResponse createSyllabusDraftFromCurrent(SyllabusOwnerReference reference) {
        return recorder.startDraftFromCurrent(reference);
    }
}
