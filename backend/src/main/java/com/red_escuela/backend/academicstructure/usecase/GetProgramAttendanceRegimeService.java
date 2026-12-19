package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.AttendanceRegimeResponse;
import com.red_escuela.backend.academicstructure.service.ProgramAttendanceRegimeEditor;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetProgramAttendanceRegimeService implements GetProgramAttendanceRegimeUseCase {

    private final ProgramAttendanceRegimeEditor editor;

    public GetProgramAttendanceRegimeService(ProgramAttendanceRegimeEditor editor) {
        this.editor = editor;
    }

    @Override
    public AttendanceRegimeResponse execute(Long programId) {
        return editor.read(programId);
    }
}
