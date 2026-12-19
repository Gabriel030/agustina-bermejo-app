package com.red_escuela.backend.academicstructure.usecase.classroom;

import com.red_escuela.backend.academicstructure.dto.ClassroomResponse;
import com.red_escuela.backend.academicstructure.dto.UpdateClassroomRequest;
import com.red_escuela.backend.academicstructure.service.ClassroomEditor;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class UpdateClassroomService implements UpdateClassroomUseCase {

    private final ClassroomEditor editor;

    public UpdateClassroomService(ClassroomEditor editor) {
        this.editor = editor;
    }

    @Override
    public ClassroomResponse update(Long id, UpdateClassroomRequest request) {
        return editor.update(id, request);
    }
}
