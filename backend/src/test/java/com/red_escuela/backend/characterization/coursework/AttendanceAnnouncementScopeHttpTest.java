package com.red_escuela.backend.characterization.coursework;

import com.red_escuela.backend.academicstructure.domain.InstructorRole;
import com.red_escuela.backend.attendance.dto.AttendanceEntry;
import com.red_escuela.backend.attendance.dto.CargarAsistenciaRequest;
import com.red_escuela.backend.attendance.entity.AttendanceStatus;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AttendanceAnnouncementScopeHttpTest extends CourseworkCharacterizationSupport {

    private static final LocalDate CLASS_DAY = LocalDate.of(2026, 3, 2);
    private static final String SCOPED_ROLE = "SCOPE_PROBE";

    @Autowired
    private PermissionSnapshotCache permissionSnapshotCache;

    private Classroom classroom(String key, String dniBase) {
        return persistClassroom(key, dniBase, persistScheme(2, true, null),
                Percentage.ofPoints(new BigDecimal("25")), 10, 10, InstructorRole.LEAD);
    }

    private long loadClassSession(Classroom classroom) throws Exception {
        postJson(classroom.teacher(), "/program-sections/" + classroom.section().getId() + "/attendance",
                new CargarAsistenciaRequest(CLASS_DAY,
                        List.of(new AttendanceEntry(classroom.enrollment().getId(), AttendanceStatus.PRESENT)), "Tema", null))
                .andExpect(status().isCreated());
        entityManager.flush();
        return jdbcTemplate.queryForObject(
                "select id from class_session where program_section_id = ? and class_date = ?",
                Long.class, classroom.section().getId(), CLASS_DAY);
    }

    private Person personWithScopedRoleOnly(String username, String dni) {
        jdbcTemplate.update("insert into role (name, label, staff) values (?, ?, true)", SCOPED_ROLE, "Sin alcance total");
        jdbcTemplate.update("""
                insert into role_permission (role, permission_id)
                select ?, id from permission
                where code in ('attendance.read_section', 'attendance.export', 'attendance.read_teacher',
                               'announcement.view_read_receipts', 'announcement.view_recipients')
                """, SCOPED_ROLE);
        permissionSnapshotCache.invalidate();
        return persistPerson(username, dni, SCOPED_ROLE);
    }

    private void assignPreceptorToProgramSection(Person person, Long sectionId) {
        jdbcTemplate.update("insert into preceptor_assignment (person_id, subject_section_id, created_by) values (?, ?, ?)",
                person.getId(), sectionId, person.getId());
    }

    private void assertAttendanceIsInvisible(Person actor, Classroom classroom, long sessionId) throws Exception {
        long sectionId = classroom.section().getId();
        getAs(actor, "/program-sections/" + sectionId + "/attendance/history").andExpect(status().isNotFound());
        getAs(actor, "/program-sections/" + sectionId + "/attendance/absence-report?minAbsences=0").andExpect(status().isNotFound());
        getAs(actor, "/program-sections/" + sectionId + "/class-book").andExpect(status().isNotFound());
        getAs(actor, "/class-sessions/" + sessionId + "/teacher-attendance").andExpect(status().isNotFound());
    }

    private void assertSectionIsInvisible(Person actor, Classroom classroom, long sessionId) throws Exception {
        assertAttendanceIsInvisible(actor, classroom, sessionId);
        getAs(actor, "/subject-sections/" + classroom.section().getId() + "/announcements/read-receipts").andExpect(status().isNotFound());
    }

    private void assertSectionIsVisible(Person actor, Classroom classroom, long sessionId) throws Exception {
        long sectionId = classroom.section().getId();
        getAs(actor, "/program-sections/" + sectionId + "/attendance/history").andExpect(status().isOk());
        getAs(actor, "/program-sections/" + sectionId + "/attendance/absence-report?minAbsences=0").andExpect(status().isOk());
        getAs(actor, "/program-sections/" + sectionId + "/class-book").andExpect(status().isOk());
        getAs(actor, "/class-sessions/" + sessionId + "/teacher-attendance").andExpect(status().isOk());
        getAs(actor, "/subject-sections/" + sectionId + "/announcements/read-receipts").andExpect(status().isOk());
    }

    @Test
    void givenRoleWithoutAccessAllSectionsAndNoLinks_whenReadingAnySection_thenNoSectionIsVisibleInTheFourControllers() throws Exception {
        Classroom classroom = classroom("sc1", "7910001");
        long sessionId = loadClassSession(classroom);
        Person probe = personWithScopedRoleOnly("sc1.probe", "79100017");

        assertSectionIsInvisible(probe, classroom, sessionId);
    }

    @Test
    void givenRoleWithoutAccessAllSectionsLinkedAsPreceptor_whenReadingSections_thenOnlyTheAssignedSectionIsVisible() throws Exception {
        Classroom assigned = classroom("sc2", "7910002");
        Classroom other = classroom("sc2b", "7910003");
        long assignedSession = loadClassSession(assigned);
        long otherSession = loadClassSession(other);
        Person probe = personWithScopedRoleOnly("sc2.probe", "79100027");
        assignPreceptorToProgramSection(probe, assigned.section().getId());

        long assignedId = assigned.section().getId();
        getAs(probe, "/program-sections/" + assignedId + "/attendance/history").andExpect(status().isOk());
        getAs(probe, "/program-sections/" + assignedId + "/class-book").andExpect(status().isOk());
        getAs(probe, "/subject-sections/" + assignedId + "/announcements/read-receipts").andExpect(status().isOk());
        assertSectionIsInvisible(probe, other, otherSession);
    }

    @Test
    void givenTeacherOnly_whenReadingASectionTheyDoNotTeach_thenNothingIsVisible() throws Exception {
        Classroom other = classroom("sc4", "7910006");
        long otherSession = loadClassSession(other);
        Person teacher = persistPerson("sc4.lonely", "79100067", "DOCENTE");
        persistInstructor(teacher);
        entityManager.flush();

        assertAttendanceIsInvisible(teacher, other, otherSession);
    }

    @Test
    void givenPreceptorRole_whenReadingAnySection_thenEverythingIsVisibleAsBefore() throws Exception {
        Classroom other = classroom("sc5", "7910007");
        long otherSession = loadClassSession(other);
        Person preceptor = persistPerson("sc5.preceptor", "79100077", "PRECEPTOR");

        assertSectionIsVisible(preceptor, other, otherSession);
    }
}
