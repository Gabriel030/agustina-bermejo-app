package com.red_escuela.backend.attendance.usecase.classbook;

import com.red_escuela.backend.attendance.dto.ClassSessionRevisionResponse;
import com.red_escuela.backend.attendance.specialist.AttendanceSectionAccessChecker;
import com.red_escuela.backend.attendance.specialist.ClassSessionRevisionReader;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListClassSessionRevisionsService implements ListClassSessionRevisionsUseCase {
    private final AttendanceSectionAccessChecker sectionAccess;
    private final ClassSessionRevisionReader revisionReader;

    public ListClassSessionRevisionsService(AttendanceSectionAccessChecker sectionAccess, ClassSessionRevisionReader revisionReader) {
        this.sectionAccess = sectionAccess;
        this.revisionReader = revisionReader;
    }

    @Override
    public List<ClassSessionRevisionResponse> listClassSessionRevisions(ListClassSessionRevisionsCommand command) {
        sectionAccess.requireSectionExists(command.kind(), command.sectionId());
        sectionAccess.requireOwnSectionIfInstructorGiven(command.kind(), command.sectionId(), command.instructorIdIfDocente());
        return revisionReader.readCorrections(command.kind(), command.sectionId(), command.classDate());
    }
}
