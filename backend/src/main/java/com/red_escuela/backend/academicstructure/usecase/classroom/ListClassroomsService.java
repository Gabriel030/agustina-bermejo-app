package com.red_escuela.backend.academicstructure.usecase.classroom;

import com.red_escuela.backend.academicstructure.dto.ClassroomResponse;
import com.red_escuela.backend.academicstructure.service.ClassroomLister;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListClassroomsService implements ListClassroomsUseCase {

    private final ClassroomLister lister;

    public ListClassroomsService(ClassroomLister lister) {
        this.lister = lister;
    }

    @Override
    public List<ClassroomResponse> list(boolean includeInactive) {
        return lister.list(includeInactive);
    }
}
