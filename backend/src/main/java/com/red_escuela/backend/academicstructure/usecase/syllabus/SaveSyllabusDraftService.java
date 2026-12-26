package com.red_escuela.backend.academicstructure.usecase.syllabus;

import com.red_escuela.backend.academicstructure.dto.SyllabusVersionResponse;
import com.red_escuela.backend.academicstructure.service.SyllabusRecorder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class SaveSyllabusDraftService implements SaveSyllabusDraftUseCase {

    private final SyllabusRecorder recorder;

    public SaveSyllabusDraftService(SyllabusRecorder recorder) {
        this.recorder = recorder;
    }

    @Override
    public SyllabusVersionResponse saveSyllabusDraft(SaveSyllabusDraftCommand command) {
        return recorder.saveDraft(command.reference(), command.content());
    }
}
