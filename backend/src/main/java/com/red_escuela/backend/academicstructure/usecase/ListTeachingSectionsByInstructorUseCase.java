package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.TeachingSectionResponse;

import java.util.List;

public interface ListTeachingSectionsByInstructorUseCase {
    List<TeachingSectionResponse> list(Long instructorId);
}
