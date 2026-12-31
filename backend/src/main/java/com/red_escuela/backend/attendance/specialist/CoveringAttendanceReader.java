package com.red_escuela.backend.attendance.specialist;

import com.red_escuela.backend.attendance.domain.CoveringSectionKind;
import com.red_escuela.backend.attendance.domain.TeacherAttendanceStatus;
import com.red_escuela.backend.attendance.dto.CoveringAttendanceResponse;
import com.red_escuela.backend.attendance.dto.RosterEntryResponse;
import com.red_escuela.backend.attendance.entity.Attendance;
import com.red_escuela.backend.attendance.entity.ClassSession;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CoveringAttendanceReader {

    private final CoveringClassDateGuard classDateGuard;
    private final CoveringAttendanceAccess coveringAccess;
    private final SectionRosterBuilder rosterBuilder;

    public CoveringAttendanceReader(CoveringClassDateGuard classDateGuard,
                                    CoveringAttendanceAccess coveringAccess,
                                    SectionRosterBuilder rosterBuilder) {
        this.classDateGuard = classDateGuard;
        this.coveringAccess = coveringAccess;
        this.rosterBuilder = rosterBuilder;
    }

    @Transactional(readOnly = true)
    public CoveringAttendanceResponse read(CoveringSectionKind kind, Long sectionId, LocalDate classDate) {
        classDateGuard.requireCoverableClass(kind, sectionId, classDate);
        Optional<ClassSession> session = coveringAccess.sessionOf(kind, sectionId, classDate);
        Map<Long, TeacherAttendanceStatus> statuses = coveringAccess.teacherStatusesOf(session);
        return new CoveringAttendanceResponse(
                session.map(ClassSession::getId).orElse(null),
                coveringAccess.accessOf(kind, sectionId, classDate),
                coveringAccess.teachersOf(kind, sectionId).stream()
                        .map(teacher -> new CoveringAttendanceResponse.CoveringTeacher(
                                teacher.instructorId(), teacher.fullName(), statuses.get(teacher.instructorId())))
                        .toList(),
                rosterOf(kind, sectionId),
                coveringAccess.attendanceOf(kind, sectionId, classDate).stream()
                        .map(this::entryOf)
                        .toList());
    }

    private List<RosterEntryResponse> rosterOf(CoveringSectionKind kind, Long sectionId) {
        return switch (kind) {
            case PROGRAM -> rosterBuilder.buildForProgramSection(sectionId);
            case COURSE -> rosterBuilder.buildForCourseSection(sectionId);
        };
    }

    private CoveringAttendanceResponse.CoveringEntry entryOf(Attendance attendance) {
        Long enrollmentId = attendance.getProgramSubjectSectionEnrollment() != null
                ? attendance.getProgramSubjectSectionEnrollment().getId()
                : attendance.getCourseSubjectSectionEnrollment().getId();
        return new CoveringAttendanceResponse.CoveringEntry(enrollmentId, attendance.getStatus());
    }
}
