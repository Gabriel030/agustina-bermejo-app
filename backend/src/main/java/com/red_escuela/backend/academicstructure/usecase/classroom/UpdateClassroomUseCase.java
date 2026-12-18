package com.red_escuela.backend.academicstructure.usecase.classroom;

import com.red_escuela.backend.academicstructure.dto.ClassroomResponse;
import com.red_escuela.backend.academicstructure.dto.UpdateClassroomRequest;

public interface UpdateClassroomUseCase {
    ClassroomResponse update(Long id, UpdateClassroomRequest request);
}
