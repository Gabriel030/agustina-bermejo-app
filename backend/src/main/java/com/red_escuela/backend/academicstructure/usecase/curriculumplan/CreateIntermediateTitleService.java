package com.red_escuela.backend.academicstructure.usecase.curriculumplan;

import com.red_escuela.backend.academicstructure.dto.IntermediateTitleResponse;
import com.red_escuela.backend.academicstructure.dto.SaveIntermediateTitleRequest;
import com.red_escuela.backend.academicstructure.service.IntermediateTitleReader;
import com.red_escuela.backend.academicstructure.service.IntermediateTitleRecorder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CreateIntermediateTitleService implements CreateIntermediateTitleUseCase {

    private final IntermediateTitleRecorder recorder;
    private final IntermediateTitleReader reader;

    public CreateIntermediateTitleService(IntermediateTitleRecorder recorder, IntermediateTitleReader reader) {
        this.recorder = recorder;
        this.reader = reader;
    }

    @Override
    public IntermediateTitleResponse createIntermediateTitle(Long planId, SaveIntermediateTitleRequest request) {
        return reader.read(planId, recorder.create(planId, request));
    }
}
