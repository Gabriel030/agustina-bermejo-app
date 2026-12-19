package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.AttendanceRegimeResponse;
import com.red_escuela.backend.academicstructure.service.ProgramAttendanceRegimeEditor;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class UpdateProgramAttendanceRegimeService implements UpdateProgramAttendanceRegimeUseCase {

    private final ProgramAttendanceRegimeEditor editor;

    public UpdateProgramAttendanceRegimeService(ProgramAttendanceRegimeEditor editor) {
        this.editor = editor;
    }

    @Override
    public AttendanceRegimeResponse execute(UpdateProgramAttendanceRegimeCommand command) {
        return editor.change(command.programId(), command.regime(), command.classHourMinutes());
    }
}
