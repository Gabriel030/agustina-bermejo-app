package com.red_escuela.backend.academicstructure.usecase.curriculumplan;

import com.red_escuela.backend.academicstructure.dto.IntermediateTitleResponse;
import com.red_escuela.backend.academicstructure.service.IntermediateTitleReader;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListIntermediateTitlesService implements ListIntermediateTitlesUseCase {

    private final IntermediateTitleReader reader;

    public ListIntermediateTitlesService(IntermediateTitleReader reader) {
        this.reader = reader;
    }

    @Override
    public List<IntermediateTitleResponse> listIntermediateTitles(Long planId) {
        return reader.listOfPlan(planId);
    }
}
