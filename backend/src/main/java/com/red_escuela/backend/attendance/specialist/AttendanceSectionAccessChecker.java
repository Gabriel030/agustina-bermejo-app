package com.red_escuela.backend.attendance.specialist;

import com.red_escuela.backend.academicstructure.api.HolidayFinder;
import com.red_escuela.backend.academicstructure.api.InstructorFinder;
import com.red_escuela.backend.academicstructure.api.SectionFinder;
import com.red_escuela.backend.academicstructure.api.SectionTeachingFinder;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.exception.NotOwnSectionException;
import com.red_escuela.backend.attendance.domain.ClassBookSectionKind;
import com.red_escuela.backend.attendance.entity.Attendance;
import com.red_escuela.backend.shared.scope.DataScope;
import com.red_escuela.backend.shared.scope.DataScopeResolver;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class AttendanceSectionAccessChecker {

    private final SectionTeachingFinder sectionTeachingFinder;
    private final SectionFinder sectionFinder;
    private final InstructorFinder instructorFinder;
    private final HolidayFinder holidayFinder;
    private final EntityManager entityManager;
    private final DataScopeResolver dataScopeResolver;

    public AttendanceSectionAccessChecker(SectionTeachingFinder sectionTeachingFinder,
                                    SectionFinder sectionFinder,
                                    InstructorFinder instructorFinder,
                                    HolidayFinder holidayFinder,
                                    EntityManager entityManager,
                                    DataScopeResolver dataScopeResolver) {
        this.sectionTeachingFinder = sectionTeachingFinder;
        this.sectionFinder = sectionFinder;
        this.instructorFinder = instructorFinder;
        this.holidayFinder = holidayFinder;
        this.entityManager = entityManager;
        this.dataScopeResolver = dataScopeResolver;
    }

    public boolean isOwnProgramSection(Long sectionId, Long instructorId) {
        return sectionTeachingFinder.teaches(SectionKind.PROGRAM, sectionId, instructorId);
    }

    public boolean isOwnCourseSection(Long sectionId, Long instructorId) {
        return sectionTeachingFinder.teaches(SectionKind.COURSE, sectionId, instructorId);
    }

    public void requireOwnProgramSection(Long sectionId, Long instructorId) {
        sectionTeachingFinder.requireTeaches(SectionKind.PROGRAM, sectionId, instructorId);
    }

    public void requireOwnCourseSection(Long sectionId, Long instructorId) {
        sectionTeachingFinder.requireTeaches(SectionKind.COURSE, sectionId, instructorId);
    }

    public void requireOwnProgramSectionIfInstructorGiven(Long sectionId, Long instructorIdIfDocente) {
        if (instructorIdIfDocente != null) {
            requireTeachingOrScopedLink(SectionKind.PROGRAM, sectionId, instructorIdIfDocente);
        }
    }

    public void requireOwnCourseSectionIfInstructorGiven(Long sectionId, Long instructorIdIfDocente) {
        if (instructorIdIfDocente != null) {
            requireTeachingOrScopedLink(SectionKind.COURSE, sectionId, instructorIdIfDocente);
        }
    }

    public void requireSectionExists(ClassBookSectionKind kind, Long sectionId) {
        sectionFinder.requireExists(academicKindOf(kind), sectionId);
    }

    public void requireOwnSectionIfInstructorGiven(ClassBookSectionKind kind, Long sectionId, Long instructorIdIfDocente) {
        if (instructorIdIfDocente != null) {
            requireTeachingOrScopedLink(academicKindOf(kind), sectionId, instructorIdIfDocente);
        }
    }

    public void requireOwnSection(ClassBookSectionKind kind, Long sectionId, Long instructorId) {
        sectionTeachingFinder.requireTeaches(academicKindOf(kind), sectionId, instructorId);
    }

    private void requireTeachingOrScopedLink(SectionKind kind, Long sectionId, Long instructorId) {
        if (sectionTeachingFinder.teaches(kind, sectionId, instructorId)) {
            return;
        }
        DataScope scope = dataScopeResolver.resolveForCurrentUser(ScopedInstructorIdFinder.ACCESS_ALL_SECTIONS_PERMISSION);
        if (!scopeCovers(scope, kind, sectionId)) {
            throw new NotOwnSectionException(instructorId, sectionId);
        }
    }

    private static boolean scopeCovers(DataScope scope, SectionKind kind, Long sectionId) {
        return switch (kind) {
            case PROGRAM -> scope.coversSubjectSection(sectionId);
            case COURSE -> scope.coversCourseSection(sectionId);
        };
    }

    private SectionKind academicKindOf(ClassBookSectionKind kind) {
        return switch (kind) {
            case PROGRAM -> SectionKind.PROGRAM;
            case COURSE -> SectionKind.COURSE;
        };
    }

    public void requireProgramSectionExists(Long sectionId) {
        sectionFinder.requireExists(SectionKind.PROGRAM, sectionId);
    }

    public void requireCourseSectionExists(Long sectionId) {
        sectionFinder.requireExists(SectionKind.COURSE, sectionId);
    }

    public SubjectSection findProgramSection(Long sectionId) {
        requireProgramSectionExists(sectionId);
        return entityManager.getReference(SubjectSection.class, sectionId);
    }

    public CourseSubjectSection findCourseSection(Long sectionId) {
        requireCourseSectionExists(sectionId);
        return entityManager.getReference(CourseSubjectSection.class, sectionId);
    }

    public boolean isHoliday(LocalDate date) {
        return holidayFinder.isHoliday(date);
    }

    public Instructor resolveInstructor(Long instructorId) {
        instructorFinder.requireExists(instructorId);
        return entityManager.getReference(Instructor.class, instructorId);
    }

    public void requireOwnSectionOfAttendanceIfInstructorGiven(Attendance attendance, Long instructorIdIfDocente) {
        if (instructorIdIfDocente == null) {
            return;
        }
        Long sectionId = sectionIdOf(attendance);
        if (attendance.getProgramSubjectSectionEnrollment() != null) {
            requireOwnProgramSection(sectionId, instructorIdIfDocente);
        } else {
            requireOwnCourseSection(sectionId, instructorIdIfDocente);
        }
    }

    public Long sectionIdOf(Attendance attendance) {
        if (attendance.getProgramSubjectSectionEnrollment() != null) {
            return attendance.getProgramSubjectSectionEnrollment().getSubjectSection().getId();
        }
        return attendance.getCourseSubjectSectionEnrollment().getCourseSubjectSection().getId();
    }
}
