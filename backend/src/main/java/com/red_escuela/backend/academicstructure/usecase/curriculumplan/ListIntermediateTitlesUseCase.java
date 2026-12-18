package com.red_escuela.backend.academicstructure.usecase.curriculumplan;

import com.red_escuela.backend.academicstructure.dto.IntermediateTitleResponse;

import java.util.List;

public interface ListIntermediateTitlesUseCase {
    List<IntermediateTitleResponse> listIntermediateTitles(Long planId);
}
