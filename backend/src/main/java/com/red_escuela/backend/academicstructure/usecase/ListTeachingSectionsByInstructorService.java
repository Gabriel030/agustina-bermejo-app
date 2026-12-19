package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.TeachingSectionResponse;
import com.red_escuela.backend.academicstructure.service.TeachingSectionService;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListTeachingSectionsByInstructorService implements ListTeachingSectionsByInstructorUseCase {

    private final TeachingSectionService teachingSectionService;

    public ListTeachingSectionsByInstructorService(TeachingSectionService teachingSectionService) {
        this.teachingSectionService = teachingSectionService;
    }

    @Override
    public List<TeachingSectionResponse> list(Long instructorId) {
        return teachingSectionService.listByInstructor(instructorId);
    }
}
