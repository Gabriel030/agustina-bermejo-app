package com.red_escuela.backend.academicstructure.usecase.classroom;

import com.red_escuela.backend.academicstructure.dto.ClassroomResponse;
import com.red_escuela.backend.academicstructure.dto.CreateClassroomRequest;
import com.red_escuela.backend.academicstructure.service.ClassroomCreator;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CreateClassroomService implements CreateClassroomUseCase {

    private final ClassroomCreator creator;

    public CreateClassroomService(ClassroomCreator creator) {
        this.creator = creator;
    }

    @Override
    public ClassroomResponse create(CreateClassroomRequest request) {
        return creator.create(request);
    }
}
