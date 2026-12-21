package com.red_escuela.backend.attendance.usecase.classbook;

import com.red_escuela.backend.attendance.dto.ClassSessionResponse;
import com.red_escuela.backend.attendance.specialist.AttendanceSectionAccessChecker;
import com.red_escuela.backend.attendance.specialist.ClassSessionNotesEditor;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class UpdateClassSessionNotesService implements UpdateClassSessionNotesUseCase {
    private final AttendanceSectionAccessChecker sectionAccess;
    private final ClassSessionNotesEditor notesEditor;

    public UpdateClassSessionNotesService(AttendanceSectionAccessChecker sectionAccess, ClassSessionNotesEditor notesEditor) {
        this.sectionAccess = sectionAccess;
        this.notesEditor = notesEditor;
    }

    @Override
    public ClassSessionResponse updateClassSessionNotes(UpdateClassSessionNotesCommand command) {
        sectionAccess.requireSectionExists(command.kind(), command.sectionId());
        sectionAccess.requireOwnSection(command.kind(), command.sectionId(), command.instructorId());
        return notesEditor.edit(command.kind(), command.sectionId(), command.instructorId(), command.classDate(),
                command.topic(), command.observations(), command.reason());
    }
}
