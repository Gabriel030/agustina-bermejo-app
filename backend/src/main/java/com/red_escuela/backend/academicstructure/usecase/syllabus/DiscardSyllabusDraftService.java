package com.red_escuela.backend.academicstructure.usecase.syllabus;

import com.red_escuela.backend.academicstructure.domain.SyllabusOwnerReference;
import com.red_escuela.backend.academicstructure.service.SyllabusRecorder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class DiscardSyllabusDraftService implements DiscardSyllabusDraftUseCase {

    private final SyllabusRecorder recorder;

    public DiscardSyllabusDraftService(SyllabusRecorder recorder) {
        this.recorder = recorder;
    }

    @Override
    public void discardSyllabusDraft(SyllabusOwnerReference reference) {
        recorder.discardDraft(reference);
    }
}
