package com.red_escuela.backend.attendance.specialist;

import com.red_escuela.backend.academicstructure.api.SectionInstructorFinder;
import com.red_escuela.backend.academicstructure.api.SectionInstructorView;
import com.red_escuela.backend.attendance.domain.CoveringSectionKind;
import com.red_escuela.backend.attendance.domain.CoveringAccess;
import com.red_escuela.backend.attendance.domain.TeacherAttendanceStatus;
import com.red_escuela.backend.attendance.entity.Attendance;
import com.red_escuela.backend.attendance.entity.ClassSession;
import com.red_escuela.backend.attendance.entity.TeacherAttendance;
import com.red_escuela.backend.attendance.exception.CoveringAttendanceNotAllowedException;
import com.red_escuela.backend.attendance.exception.SectionNotAssignedException;
import com.red_escuela.backend.attendance.repository.AttendanceRepository;
import com.red_escuela.backend.attendance.repository.ClassSessionRepository;
import com.red_escuela.backend.attendance.repository.TeacherAttendanceRepository;
import com.red_escuela.backend.enrollment.api.EnrollmentPreceptorScopeChecker;
import com.red_escuela.backend.enrollment.api.SectionEnrollmentFinder;
import com.red_escuela.backend.identity.api.PreceptorScopeFinder;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class CoveringAttendanceAccess {

    private static final Set<TeacherAttendanceStatus> ABSENT_STATUSES =
            Set.of(TeacherAttendanceStatus.ABSENT, TeacherAttendanceStatus.JUSTIFIED);

    private final PreceptorScopeFinder preceptorScopeFinder;
    private final EnrollmentPreceptorScopeChecker enrollmentScopeChecker;
    private final SectionEnrollmentFinder sectionEnrollmentFinder;
    private final SectionInstructorFinder sectionInstructorFinder;
    private final ClassSessionRepository classSessionRepository;
    private final TeacherAttendanceRepository teacherAttendanceRepository;
    private final AttendanceRepository attendanceRepository;
    private final AttendanceActorResolver actorResolver;

    public CoveringAttendanceAccess(PreceptorScopeFinder preceptorScopeFinder,
                                    EnrollmentPreceptorScopeChecker enrollmentScopeChecker,
                                    SectionEnrollmentFinder sectionEnrollmentFinder,
                                    SectionInstructorFinder sectionInstructorFinder,
                                    ClassSessionRepository classSessionRepository,
                                    TeacherAttendanceRepository teacherAttendanceRepository,
                                    AttendanceRepository attendanceRepository,
                                    AttendanceActorResolver actorResolver) {
        this.preceptorScopeFinder = preceptorScopeFinder;
        this.enrollmentScopeChecker = enrollmentScopeChecker;
        this.sectionEnrollmentFinder = sectionEnrollmentFinder;
        this.sectionInstructorFinder = sectionInstructorFinder;
        this.classSessionRepository = classSessionRepository;
        this.teacherAttendanceRepository = teacherAttendanceRepository;
        this.attendanceRepository = attendanceRepository;
        this.actorResolver = actorResolver;
    }

    public void requireAssigned(CoveringSectionKind kind, Long sectionId) {
        if (!isAssigned(kind, sectionId, actorResolver.currentActor().getId())) {
            throw new SectionNotAssignedException(sectionId);
        }
    }

    public Optional<ClassSession> sessionOf(CoveringSectionKind kind, Long sectionId, LocalDate classDate) {
        return switch (kind) {
            case PROGRAM -> classSessionRepository.findBySubjectSectionIdAndClassDate(sectionId, classDate);
            case COURSE -> classSessionRepository.findByCourseSubjectSectionIdAndClassDate(sectionId, classDate);
        };
    }

    public List<SectionInstructorView> teachersOf(CoveringSectionKind kind, Long sectionId) {
        return switch (kind) {
            case PROGRAM -> sectionInstructorFinder.findProgramSectionInstructors(sectionId);
            case COURSE -> sectionInstructorFinder.findCourseSectionInstructors(sectionId);
        };
    }

    public Map<Long, TeacherAttendanceStatus> teacherStatusesOf(Optional<ClassSession> session) {
        return session
                .map(found -> teacherAttendanceRepository.findByClassSessionIdOrderByIdAsc(found.getId()).stream()
                        .collect(Collectors.toMap(record -> record.getInstructor().getId(), TeacherAttendance::getStatus)))
                .orElseGet(Map::of);
    }

    public List<Attendance> attendanceOf(CoveringSectionKind kind, Long sectionId, LocalDate classDate) {
        return switch (kind) {
            case PROGRAM -> sectionEnrollmentFinder.findActiveInProgramSection(sectionId).stream()
                    .map(enrollment -> attendanceRepository
                            .findByProgramSubjectSectionEnrollmentIdAndClassDate(enrollment.getId(), classDate))
                    .flatMap(Optional::stream)
                    .toList();
            case COURSE -> sectionEnrollmentFinder.findActiveInCourseSection(sectionId).stream()
                    .map(enrollment -> attendanceRepository
                            .findByCourseSubjectSectionEnrollmentIdAndClassDate(enrollment.getId(), classDate))
                    .flatMap(Optional::stream)
                    .toList();
        };
    }

    public CoveringAccess accessOf(CoveringSectionKind kind, Long sectionId, LocalDate classDate) {
        if (attendanceOf(kind, sectionId, classDate).stream().map(Attendance::getRecordedBy).anyMatch(Objects::nonNull)) {
            return CoveringAccess.TAKEN_BY_TEACHER;
        }
        Map<Long, TeacherAttendanceStatus> statuses = teacherStatusesOf(sessionOf(kind, sectionId, classDate));
        boolean everyTeacherAbsent = teachersOf(kind, sectionId).stream().allMatch(teacher -> {
            TeacherAttendanceStatus status = statuses.get(teacher.instructorId());
            return status != null && ABSENT_STATUSES.contains(status);
        });
        return everyTeacherAbsent ? CoveringAccess.ALLOWED : CoveringAccess.TEACHER_NOT_ABSENT;
    }

    public void requireAllowed(CoveringSectionKind kind, Long sectionId, LocalDate classDate) {
        CoveringAccess access = accessOf(kind, sectionId, classDate);
        if (access == CoveringAccess.TAKEN_BY_TEACHER) {
            throw new CoveringAttendanceNotAllowedException("El docente ya tomó la asistencia de esta clase");
        }
        if (access == CoveringAccess.TEACHER_NOT_ABSENT) {
            throw new CoveringAttendanceNotAllowedException("Primero registrá que el docente está ausente");
        }
    }

    private boolean isAssigned(CoveringSectionKind kind, Long sectionId, Long personId) {
        return switch (kind) {
            case PROGRAM -> preceptorScopeFinder.assignedSubjectSectionIds(personId).contains(sectionId)
                    || hasStudentOfAssignedCohort(sectionId, preceptorScopeFinder.assignedProgramCohortIds(personId));
            case COURSE -> preceptorScopeFinder.assignedCourseSectionIds(personId).contains(sectionId);
        };
    }

    private boolean hasStudentOfAssignedCohort(Long sectionId, Set<Long> programCohortIds) {
        return !programCohortIds.isEmpty() && sectionEnrollmentFinder.findActiveInProgramSection(sectionId).stream()
                .anyMatch(enrollment -> enrollmentScopeChecker.isProgramEnrollmentInScope(
                        enrollment.getProgramEnrollment().getId(), Set.of(), programCohortIds));
    }
}
