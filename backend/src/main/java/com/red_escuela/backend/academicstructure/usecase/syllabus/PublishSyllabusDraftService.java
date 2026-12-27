package com.red_escuela.backend.academicstructure.usecase.syllabus;

import com.red_escuela.backend.academicstructure.domain.SyllabusOwnerReference;
import com.red_escuela.backend.academicstructure.dto.SyllabusVersionResponse;
import com.red_escuela.backend.academicstructure.service.SyllabusRecorder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class PublishSyllabusDraftService implements PublishSyllabusDraftUseCase {

    private final SyllabusRecorder recorder;

    public PublishSyllabusDraftService(SyllabusRecorder recorder) {
        this.recorder = recorder;
    }

    @Override
    public SyllabusVersionResponse publishSyllabusDraft(SyllabusOwnerReference reference) {
        return recorder.publish(reference);
    }
}
