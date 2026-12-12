package com.red_escuela.backend.attendance.usecase.classbook;

import com.red_escuela.backend.attendance.dto.ExportedAttendanceFile;
import com.red_escuela.backend.attendance.specialist.AttendanceSectionAccessChecker;
import com.red_escuela.backend.attendance.specialist.ClassBookExporter;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ExportClassBookService implements ExportClassBookUseCase {
    private final AttendanceSectionAccessChecker sectionAccess;
    private final ClassBookExporter classBookExporter;

    public ExportClassBookService(AttendanceSectionAccessChecker sectionAccess, ClassBookExporter classBookExporter) {
        this.sectionAccess = sectionAccess;
        this.classBookExporter = classBookExporter;
    }

    @Override
    public ExportedAttendanceFile exportClassBook(ExportClassBookCommand command) {
        sectionAccess.requireSectionExists(command.kind(), command.sectionId());
        sectionAccess.requireOwnSectionIfInstructorGiven(command.kind(), command.sectionId(), command.instructorIdIfDocente());
        return classBookExporter.export(command.kind(), command.sectionId(), command.format());
    }
}
