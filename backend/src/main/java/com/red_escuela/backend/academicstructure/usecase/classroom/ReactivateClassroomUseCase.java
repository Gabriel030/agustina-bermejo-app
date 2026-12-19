package com.red_escuela.backend.academicstructure.usecase.classroom;

import com.red_escuela.backend.academicstructure.dto.ClassroomResponse;

public interface ReactivateClassroomUseCase {
    ClassroomResponse reactivate(Long id);
}
