package com.red_escuela.backend.academicstructure.usecase.classroom;

import com.red_escuela.backend.academicstructure.dto.ClassroomResponse;
import com.red_escuela.backend.academicstructure.service.ClassroomEditor;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ReactivateClassroomService implements ReactivateClassroomUseCase {

    private final ClassroomEditor editor;

    public ReactivateClassroomService(ClassroomEditor editor) {
        this.editor = editor;
    }

    @Override
    public ClassroomResponse reactivate(Long id) {
        return editor.reactivate(id);
    }
}
