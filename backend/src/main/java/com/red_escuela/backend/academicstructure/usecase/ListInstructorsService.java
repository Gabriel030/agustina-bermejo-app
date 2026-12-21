package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.InstructorSummaryResponse;
import com.red_escuela.backend.academicstructure.service.InstructorLister;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListInstructorsService implements ListInstructorsUseCase {

    private final InstructorLister instructorLister;

    public ListInstructorsService(InstructorLister instructorLister) {
        this.instructorLister = instructorLister;
    }

    @Override
    public List<InstructorSummaryResponse> list() {
        return instructorLister.listAll().stream().map(InstructorSummaryResponse::from).toList();
    }
}
