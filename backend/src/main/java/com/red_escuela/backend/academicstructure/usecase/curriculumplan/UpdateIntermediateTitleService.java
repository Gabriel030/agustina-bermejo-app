package com.red_escuela.backend.academicstructure.usecase.curriculumplan;

import com.red_escuela.backend.academicstructure.dto.IntermediateTitleResponse;
import com.red_escuela.backend.academicstructure.dto.SaveIntermediateTitleRequest;
import com.red_escuela.backend.academicstructure.service.IntermediateTitleReader;
import com.red_escuela.backend.academicstructure.service.IntermediateTitleRecorder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class UpdateIntermediateTitleService implements UpdateIntermediateTitleUseCase {

    private final IntermediateTitleRecorder recorder;
    private final IntermediateTitleReader reader;

    public UpdateIntermediateTitleService(IntermediateTitleRecorder recorder, IntermediateTitleReader reader) {
        this.recorder = recorder;
        this.reader = reader;
    }

    @Override
    public IntermediateTitleResponse updateIntermediateTitle(Long planId, Long titleId,
                                                             SaveIntermediateTitleRequest request) {
        recorder.update(planId, titleId, request);
        return reader.read(planId, titleId);
    }
}
