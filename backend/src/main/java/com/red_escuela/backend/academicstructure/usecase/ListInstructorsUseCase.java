package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.InstructorSummaryResponse;

import java.util.List;

public interface ListInstructorsUseCase {
    List<InstructorSummaryResponse> list();
}
