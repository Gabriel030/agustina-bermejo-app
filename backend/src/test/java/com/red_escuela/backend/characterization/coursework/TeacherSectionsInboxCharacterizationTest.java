package com.red_escuela.backend.characterization.coursework;

import com.red_escuela.backend.academicstructure.domain.InstructorRole;
import com.red_escuela.backend.academicstructure.entity.Classroom;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.SectionScheduleSlot;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.SubjectSectionInstructor;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.evaluation.entity.GradeItem;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.evaluation.entity.SectionEvaluationConfig;
import com.red_escuela.backend.evaluation.entity.SectionEvaluationConfigStatus;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.domain.StatusType;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TeacherSectionsInboxCharacterizationTest extends CourseworkCharacterizationSupport {

    private static final String CURRENT = "/me/teaching-sections/current";
    private static final String HISTORY = "/me/teaching-sections/history";

    private Term recentTerm(SubjectSection section, int startedDaysAgo, int endsInDays) {
        Term term = section.getTerm();
        term.setStartDate(LocalDateTime.now().minusDays(startedDaysAgo));
        term.setEndDate(LocalDateTime.now().plusDays(endsInDays));
        entityManager.flush();
        return term;
    }

    private SubjectSection additionalSection(Classroom classroom, String key, String code, int students) {
        Subject subject = persistSubject("Materia " + key);
        Program program = persistProgram("Carrera " + key, 10);
        persistPlanEntry(program, subject, 5);
        Term term = persistTerm(LocalDateTime.now().minusDays(3), LocalDateTime.now().plusDays(90));
        SubjectSection section = new SubjectSection();
        section.setName("Comision " + key);
        section.setCode(code);
        section.setSubject(subject);
        section.setTerm(term);
        section.setCapacity(30);
        section.setStatus(StatusType.ACTIVE);
        entityManager.persist(section);
        SubjectSectionInstructor assignment = new SubjectSectionInstructor();
        assignment.setSection(section);
        assignment.setInstructor(classroom.instructor());
        assignment.setRole(InstructorRole.ASSISTANT);
        entityManager.persist(assignment);
        for (int index = 0; index < students; index++) {
            enroll(section, program, key + index, 1);
        }
        entityManager.flush();
        return section;
    }

    private SubjectSectionEnrollment enroll(SubjectSection section, Program program, String key, int attempt) {
        Person person = persistPerson(key + ".extra", "9" + Math.abs(key.hashCode() % 10000000), "ALUMNO");
        Student student = persistStudent(person);
        ProgramEnrollment programEnrollment = new ProgramEnrollment();
        programEnrollment.setStudent(student);
        programEnrollment.setProgram(program);
        programEnrollment.setStatus(ProgramEnrollmentStatus.ENROLLED);
        programEnrollment.setEnrollmentDate(LocalDateTime.now());
        entityManager.persist(programEnrollment);
        SubjectSectionEnrollment enrollment = new SubjectSectionEnrollment();
        enrollment.setStudent(student);
        enrollment.setProgramEnrollment(programEnrollment);
        enrollment.setSubjectSection(section);
        enrollment.setStatus(EnrollmentStatus.IN_PROGRESS);
        enrollment.setEnrolledAt(LocalDateTime.now());
        enrollment.setAttemptNumber(attempt);
        entityManager.persist(enrollment);
        return enrollment;
    }

    private Classroom classroomOf(String key, String dni) {
        return classroomOf(key, dni, "DM01-2026A-01");
    }

    private Classroom classroomOf(String key, String dni, String code) {
        Classroom classroom = persistClassroom(key, dni, null, null, 10, 10, InstructorRole.LEAD);
        entityManager.flush();
        jdbcTemplate.update("update subject_section set code = ? where id = ?", code, classroom.section().getId());
        recentTerm(classroom.section(), 3, 90);
        return classroom;
    }

    private JsonNode firstRow(JsonNode page) {
        return page.get("items").get(0);
    }

    @Test
    void currentSectionExposesCodeRoleCareerStudentsAndUpToDatePending() throws Exception {
        Classroom classroom = classroomOf("inb1", "7810001");

        JsonNode page = bodyOf(getAs(classroom.teacher(), CURRENT).andExpect(status().isOk()));

        JsonNode row = firstRow(page);
        assertThat(row.get("kind").asText()).isEqualTo("PROGRAM");
        assertThat(row.get("code").asText()).isEqualTo("DM01-2026A-01");
        assertThat(row.get("role").asText()).isEqualTo("LEAD");
        assertThat(row.get("subjectName").asText()).isEqualTo("Materia inb1");
        assertThat(row.get("careerName").asText()).isEqualTo("Carrera inb1");
        assertThat(row.get("studentCount").asInt()).isEqualTo(1);
        assertThat(row.get("repeatingCount").asInt()).isZero();
        assertThat(row.get("pending").get("kind").asText()).isEqualTo("UP_TO_DATE");
        assertThat(page.get("totalElements").asLong()).isEqualTo(1);
        assertThat(page.get("summary").get("currentCount").asLong()).isEqualTo(1);
        assertThat(page.get("summary").get("attentionCount").asLong()).isZero();
        assertThat(page.get("summary").get("careers").get(0).asText()).isEqualTo("Carrera inb1");
    }

    @Test
    void repeatingStudentsAreCountedSeparately() throws Exception {
        Classroom classroom = classroomOf("inb2", "7810002");
        enroll(classroom.section(), classroom.programEnrollment().getProgram(), "inb2r", 2);
        entityManager.flush();

        JsonNode row = firstRow(bodyOf(getAs(classroom.teacher(), CURRENT).andExpect(status().isOk())));

        assertThat(row.get("studentCount").asInt()).isEqualTo(2);
        assertThat(row.get("repeatingCount").asInt()).isEqualTo(1);
    }

    @Test
    void draftConfigurationPastItsDeadlineIsLateWithTheDeadlineDate() throws Exception {
        Classroom classroom = classroomOf("inb3", "7810003");
        recentTerm(classroom.section(), 60, 90);
        SectionEvaluationConfig config = new SectionEvaluationConfig();
        config.setSubjectSection(classroom.section());
        config.setStatus(SectionEvaluationConfigStatus.DRAFT);
        entityManager.persist(config);
        entityManager.flush();

        JsonNode page = bodyOf(getAs(classroom.teacher(), CURRENT).andExpect(status().isOk()));

        JsonNode pending = firstRow(page).get("pending");
        assertThat(pending.get("kind").asText()).isEqualTo("LATE");
        assertThat(pending.get("date").asText()).isNotBlank();
        assertThat(page.get("summary").get("attentionCount").asLong()).isEqualTo(1);
    }

    @Test
    void rejectedConfigurationIsReportedAsRejected() throws Exception {
        Classroom classroom = classroomOf("inb4", "7810004");
        SectionEvaluationConfig config = new SectionEvaluationConfig();
        config.setSubjectSection(classroom.section());
        config.setStatus(SectionEvaluationConfigStatus.REJECTED);
        config.setReviewedAt(LocalDateTime.now().minusDays(1));
        entityManager.persist(config);
        entityManager.flush();

        JsonNode pending = firstRow(bodyOf(getAs(classroom.teacher(), CURRENT).andExpect(status().isOk()))).get("pending");

        assertThat(pending.get("kind").asText()).isEqualTo("REJECTED");
        assertThat(pending.get("date").asText()).isEqualTo(LocalDateTime.now().minusDays(1).toLocalDate().toString());
    }

    @Test
    void submittedConfigurationIsAwaitingDirection() throws Exception {
        Classroom classroom = classroomOf("inb5", "7810005");
        SectionEvaluationConfig config = new SectionEvaluationConfig();
        config.setSubjectSection(classroom.section());
        config.setStatus(SectionEvaluationConfigStatus.PENDING_APPROVAL);
        config.setSubmittedAt(LocalDateTime.now().minusDays(2));
        entityManager.persist(config);
        entityManager.flush();

        JsonNode pending = firstRow(bodyOf(getAs(classroom.teacher(), CURRENT).andExpect(status().isOk()))).get("pending");

        assertThat(pending.get("kind").asText()).isEqualTo("AWAITING_DIRECTION");
    }

    @Test
    void unpublishedGradesAreReportedWithTheirCountAndLabel() throws Exception {
        Classroom classroom = classroomOf("inb6", "7810006");
        GradeItem item = new GradeItem();
        item.setProgramSubjectSectionEnrollment(classroom.enrollment());
        item.setType(GradeItemType.EXAM);
        item.setSequenceNumber(1);
        item.setScore(Grade.of(BigDecimal.valueOf(7.0)));
        entityManager.persist(item);
        entityManager.flush();

        JsonNode pending = firstRow(bodyOf(getAs(classroom.teacher(), CURRENT).andExpect(status().isOk()))).get("pending");

        assertThat(pending.get("kind").asText()).isEqualTo("GRADES_UNPUBLISHED");
        assertThat(pending.get("count").asInt()).isEqualTo(1);
        assertThat(pending.get("assessmentName").asText()).isEqualTo("1er parcial");
    }

    @Test
    void publishedGradesAreNotPending() throws Exception {
        Classroom classroom = classroomOf("inb7", "7810007");
        GradeItem item = new GradeItem();
        item.setProgramSubjectSectionEnrollment(classroom.enrollment());
        item.setType(GradeItemType.EXAM);
        item.setSequenceNumber(1);
        item.setScore(Grade.of(BigDecimal.valueOf(7.0)));
        entityManager.persist(item);
        entityManager.flush();
        publishItem(classroom, GradeItemType.EXAM, 1);

        JsonNode pending = firstRow(bodyOf(getAs(classroom.teacher(), CURRENT).andExpect(status().isOk()))).get("pending");

        assertThat(pending.get("kind").asText()).isEqualTo("UP_TO_DATE");
    }

    @Test
    void sectionWithPastClassesAndNoAttendanceIsAttendancePendingAndExposesSlotsAndNextClass() throws Exception {
        Classroom classroom = classroomOf("inb8", "7810008");
        com.red_escuela.backend.academicstructure.entity.Classroom room = new com.red_escuela.backend.academicstructure.entity.Classroom();
        room.setName("Aula inb8");
        room.setCapacity(30);
        entityManager.persist(room);
        for (DayOfWeek day : DayOfWeek.values()) {
            SectionScheduleSlot slot = new SectionScheduleSlot();
            slot.setSubjectSection(classroom.section());
            slot.setClassroom(room);
            slot.setDayOfWeek(day);
            slot.setStartTime(LocalTime.of(0, 0));
            slot.setEndTime(LocalTime.of(0, 30));
            entityManager.persist(slot);
        }
        entityManager.flush();

        JsonNode row = firstRow(bodyOf(getAs(classroom.teacher(), CURRENT).andExpect(status().isOk())));

        assertThat(row.get("slots")).hasSize(7);
        assertThat(row.get("slots").get(0).get("classroomName").asText()).isEqualTo("Aula inb8");
        assertThat(row.get("nextClass").get("date").asText()).isNotBlank();
        assertThat(row.get("pending").get("kind").asText()).isEqualTo("ATTENDANCE_PENDING");
    }

    @Test
    void filtersByQueryCareerAndPendingAndSortsByStudents() throws Exception {
        Classroom classroom = classroomOf("inb9", "7810009");
        additionalSection(classroom, "inb9b", "PE11-2026A-02", 3);

        JsonNode all = bodyOf(getAs(classroom.teacher(), CURRENT).andExpect(status().isOk()));
        assertThat(all.get("totalElements").asLong()).isEqualTo(2);
        assertThat(all.get("summary").get("careers")).hasSize(2);

        JsonNode byCode = bodyOf(getAs(classroom.teacher(), CURRENT + "?q=pe11").andExpect(status().isOk()));
        assertThat(byCode.get("totalElements").asLong()).isEqualTo(1);
        assertThat(firstRow(byCode).get("code").asText()).isEqualTo("PE11-2026A-02");
        assertThat(firstRow(byCode).get("role").asText()).isEqualTo("ASSISTANT");

        JsonNode bySubject = bodyOf(getAs(classroom.teacher(), CURRENT + "?q=MATERIA INB9B").andExpect(status().isOk()));
        assertThat(bySubject.get("totalElements").asLong()).isEqualTo(1);

        JsonNode byCareer = bodyOf(getAs(classroom.teacher(), CURRENT + "?career=Carrera inb9").andExpect(status().isOk()));
        assertThat(byCareer.get("totalElements").asLong()).isEqualTo(1);
        assertThat(firstRow(byCareer).get("code").asText()).isEqualTo("DM01-2026A-01");

        JsonNode needsAttention = bodyOf(getAs(classroom.teacher(), CURRENT + "?pending=ATTENTION").andExpect(status().isOk()));
        assertThat(needsAttention.get("totalElements").asLong()).isZero();
        assertThat(needsAttention.get("summary").get("currentCount").asLong()).isEqualTo(2);

        JsonNode byStudentsDesc = bodyOf(getAs(classroom.teacher(), CURRENT + "?sort=STUDENTS_DESC").andExpect(status().isOk()));
        assertThat(firstRow(byStudentsDesc).get("studentCount").asInt()).isEqualTo(3);
        JsonNode byStudentsAsc = bodyOf(getAs(classroom.teacher(), CURRENT + "?sort=STUDENTS_ASC").andExpect(status().isOk()));
        assertThat(firstRow(byStudentsAsc).get("studentCount").asInt()).isEqualTo(1);
    }

    @Test
    void currentSectionsArePaginated() throws Exception {
        Classroom classroom = classroomOf("inb10", "7810010");
        additionalSection(classroom, "inb10b", "PE11-2026A-03", 1);
        additionalSection(classroom, "inb10c", "PE11-2026A-04", 1);

        JsonNode first = bodyOf(getAs(classroom.teacher(), CURRENT + "?size=2&page=0").andExpect(status().isOk()));
        JsonNode second = bodyOf(getAs(classroom.teacher(), CURRENT + "?size=2&page=1").andExpect(status().isOk()));

        assertThat(first.get("items")).hasSize(2);
        assertThat(second.get("items")).hasSize(1);
        assertThat(first.get("totalElements").asLong()).isEqualTo(3);
        assertThat(first.get("size").asInt()).isEqualTo(2);
    }

    @Test
    void endedSectionsMoveToTheHistoryWithPeriodAndOpenClosure() throws Exception {
        Classroom classroom = classroomOf("inb11", "7810011");
        Term term = classroom.section().getTerm();
        term.setStartDate(LocalDateTime.now().minusDays(200));
        term.setEndDate(LocalDateTime.now().minusDays(10));
        entityManager.flush();
        additionalSection(classroom, "inb11b", "PE11-2026A-05", 1);

        JsonNode current = bodyOf(getAs(classroom.teacher(), CURRENT).andExpect(status().isOk()));
        JsonNode history = bodyOf(getAs(classroom.teacher(), HISTORY).andExpect(status().isOk()));

        assertThat(current.get("totalElements").asLong()).isEqualTo(1);
        assertThat(current.get("summary").get("historyCount").asLong()).isEqualTo(1);
        assertThat(history.get("totalElements").asLong()).isEqualTo(1);
        JsonNode row = firstRow(history);
        assertThat(row.get("code").asText()).isEqualTo("DM01-2026A-01");
        assertThat(row.get("termName").asText()).isEqualTo("2026-1C");
        assertThat(row.get("studentCount").asInt()).isEqualTo(1);
        assertThat(row.get("closureStatus").asText()).isEqualTo("OPEN");
        assertThat(row.get("result").isNull()).isTrue();
        assertThat(history.get("summary").get("currentCount").asLong()).isEqualTo(1);
    }

    @Test
    void historyCanBeSearchedByCode() throws Exception {
        Classroom classroom = classroomOf("inb12", "7810012");
        classroom.section().getTerm().setEndDate(LocalDateTime.now().minusDays(1));
        entityManager.flush();

        assertThat(bodyOf(getAs(classroom.teacher(), HISTORY + "?q=dm01").andExpect(status().isOk())).get("totalElements").asLong())
                .isEqualTo(1);
        assertThat(bodyOf(getAs(classroom.teacher(), HISTORY + "?q=zz99").andExpect(status().isOk())).get("totalElements").asLong())
                .isZero();
    }

    @Test
    void otherTeachersSectionsAreNotListed() throws Exception {
        Classroom mine = classroomOf("inb13", "7810013");
        Classroom other = classroomOf("inb14", "7810014", "DM01-2026A-02");

        JsonNode page = bodyOf(getAs(mine.teacher(), CURRENT).andExpect(status().isOk()));

        assertThat(page.get("totalElements").asLong()).isEqualTo(1);
        assertThat(firstRow(page).get("sectionId").asLong()).isEqualTo(mine.section().getId());
        assertThat(other.section().getId()).isNotEqualTo(mine.section().getId());
    }

    @Test
    void nonTeacherRolesAreForbidden() throws Exception {
        Classroom classroom = classroomOf("inb15", "7810015");

        getAs(classroom.student(), CURRENT).andExpect(status().isForbidden());
        getAs(classroom.student(), HISTORY).andExpect(status().isForbidden());
        Person director = persistPerson("inb15.director", "78100157", "DIRECTOR");
        getAs(director, CURRENT).andExpect(status().isForbidden());
    }
}
