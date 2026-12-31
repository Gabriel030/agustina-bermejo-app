package com.red_escuela.backend.attendance.specialist;

import com.red_escuela.backend.academicstructure.api.SectionClosureGuard;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.attendance.domain.CoveringSectionKind;
import com.red_escuela.backend.attendance.entity.ClassSession;
import com.red_escuela.backend.attendance.entity.ClassSessionStatus;
import com.red_escuela.backend.attendance.exception.ClassOnHolidayException;
import com.red_escuela.backend.attendance.exception.ClassSessionCanceledException;
import java.time.LocalDate;
import org.springframework.stereotype.Service;

@Service
public class CoveringClassDateGuard {

    private final AttendanceSectionAccessChecker sectionAccess;
    private final ClassDateValidator classDateValidator;
    private final SectionClosureGuard sectionClosureGuard;
    private final CoveringAttendanceAccess coveringAccess;

    public CoveringClassDateGuard(AttendanceSectionAccessChecker sectionAccess,
                                  ClassDateValidator classDateValidator,
                                  SectionClosureGuard sectionClosureGuard,
                                  CoveringAttendanceAccess coveringAccess) {
        this.sectionAccess = sectionAccess;
        this.classDateValidator = classDateValidator;
        this.sectionClosureGuard = sectionClosureGuard;
        this.coveringAccess = coveringAccess;
    }

    public void requireCoverableClass(CoveringSectionKind kind, Long sectionId, LocalDate classDate) {
        switch (kind) {
            case PROGRAM -> sectionAccess.requireProgramSectionExists(sectionId);
            case COURSE -> sectionAccess.requireCourseSectionExists(sectionId);
        }
        coveringAccess.requireAssigned(kind, sectionId);
        sectionClosureGuard.requireNotClosed(
                kind == CoveringSectionKind.PROGRAM ? SectionKind.PROGRAM : SectionKind.COURSE, sectionId);
        switch (kind) {
            case PROGRAM -> classDateValidator.requireValidProgramClassDate(sectionId, classDate);
            case COURSE -> classDateValidator.requireValidCourseClassDate(sectionId, classDate);
        }
        if (sectionAccess.isHoliday(classDate)) {
            throw new ClassOnHolidayException(classDate);
        }
        if (coveringAccess.sessionOf(kind, sectionId, classDate)
                .map(ClassSession::getStatus)
                .filter(status -> status == ClassSessionStatus.CANCELED)
                .isPresent()) {
            throw new ClassSessionCanceledException(classDate);
        }
    }
}
