package com.red_escuela.backend.attendance.usecase.classbook;

import com.red_escuela.backend.attendance.dto.ClassBookPageResponse;
import com.red_escuela.backend.attendance.specialist.AttendanceSectionAccessChecker;
import com.red_escuela.backend.attendance.specialist.ClassBookReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListClassBookService implements ListClassBookUseCase {
    private final AttendanceSectionAccessChecker sectionAccess;
    private final ClassBookReader classBookReader;

    public ListClassBookService(AttendanceSectionAccessChecker sectionAccess, ClassBookReader classBookReader) {
        this.sectionAccess = sectionAccess;
        this.classBookReader = classBookReader;
    }

    @Override
    public ClassBookPageResponse listClassBook(ListClassBookCommand command) {
        sectionAccess.requireSectionExists(command.kind(), command.sectionId());
        sectionAccess.requireOwnSectionIfInstructorGiven(command.kind(), command.sectionId(), command.instructorIdIfDocente());
        return classBookReader.readPage(command.kind(), command.sectionId(), command.page(), command.size());
    }
}
