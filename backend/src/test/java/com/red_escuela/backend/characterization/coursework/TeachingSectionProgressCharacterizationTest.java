package com.red_escuela.backend.characterization.coursework;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.SectionScheduleSlot;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.attendance.entity.ClassSession;
import com.red_escuela.backend.attendance.entity.ClassSessionStatus;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.evaluation.entity.ClosureFinalCondition;
import com.red_escuela.backend.evaluation.entity.ClosureStatus;
import com.red_escuela.backend.evaluation.entity.CommissionClosure;
import com.red_escuela.backend.evaluation.entity.CommissionClosureStudent;
import com.red_escuela.backend.evaluation.entity.GradeItem;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.shared.domain.Grade;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TeachingSectionProgressCharacterizationTest extends CourseworkCharacterizationSupport {

    private static final String PROGRESS = "/me/teaching-sections/progress";

    private Classroom classroomOf(String key, String dni) {
        Classroom classroom = persistClassroom(key, dni, null, null, 10, 10,
                com.red_escuela.backend.academicstructure.domain.InstructorRole.LEAD);
        Term term = classroom.section().getTerm();
        term.setStartDate(LocalDateTime.now().minusDays(3));
        term.setEndDate(LocalDateTime.now().plusDays(90));
        entityManager.flush();
        return classroom;
    }

    private void persistScore(Classroom classroom, GradeItemType type, int sequence) {
        GradeItem item = new GradeItem();
        item.setProgramSubjectSectionEnrollment(classroom.enrollment());
        item.setType(type);
        item.setSequenceNumber(sequence);
        item.setScore(Grade.of(BigDecimal.valueOf(7.0)));
        entityManager.persist(item);
        entityManager.flush();
    }

    private void persistDailySlots(Classroom classroom) {
        com.red_escuela.backend.academicstructure.entity.Classroom room = new com.red_escuela.backend.academicstructure.entity.Classroom();
        room.setName("Aula " + classroom.section().getId());
        room.setCapacity(30);
        entityManager.persist(room);
        for (DayOfWeek day : DayOfWeek.values()) {
            SectionScheduleSlot slot = new SectionScheduleSlot();
            slot.setSubjectSection(classroom.section());
            slot.setClassroom(room);
            slot.setDayOfWeek(day);
            slot.setStartTime(LocalTime.of(0, 0));
            slot.setEndTime(LocalTime.of(0, 1));
            entityManager.persist(slot);
        }
        entityManager.flush();
    }

    private SubjectSectionEnrollment enroll(Classroom classroom, String key) {
        Person person = persistPerson(key + ".extra", "9" + Math.abs(key.hashCode() % 10000000), "ALUMNO");
        Student student = persistStudent(person);
        Program program = classroom.programEnrollment().getProgram();
        ProgramEnrollment programEnrollment = new ProgramEnrollment();
        programEnrollment.setStudent(student);
        programEnrollment.setProgram(program);
        programEnrollment.setStatus(ProgramEnrollmentStatus.ENROLLED);
        programEnrollment.setEnrollmentDate(LocalDateTime.now());
        entityManager.persist(programEnrollment);
        SubjectSectionEnrollment enrollment = new SubjectSectionEnrollment();
        enrollment.setStudent(student);
        enrollment.setProgramEnrollment(programEnrollment);
        enrollment.setSubjectSection(classroom.section());
        enrollment.setStatus(EnrollmentStatus.IN_PROGRESS);
        enrollment.setEnrolledAt(LocalDateTime.now());
        enrollment.setAttemptNumber(1);
        entityManager.persist(enrollment);
        entityManager.flush();
        return enrollment;
    }

    private CommissionClosure persistClosure(Classroom classroom, ClosureStatus status) {
        CommissionClosure closure = CommissionClosure.builder().sectionKind(SectionKind.PROGRAM)
                .sectionId(classroom.section().getId()).status(status).lockVersion(0L)
                .reportNumber(status == ClosureStatus.CLOSED ? "A-1" : null)
                .closedAt(status == ClosureStatus.CLOSED ? LocalDateTime.now() : null)
                .closedAutomatically(status == ClosureStatus.CLOSED).build();
        entityManager.persist(closure);
        entityManager.flush();
        return closure;
    }

    private void persistSnapshot(CommissionClosure closure, SubjectSectionEnrollment enrollment, ClosureFinalCondition condition) {
        entityManager.persist(CommissionClosureStudent.builder().closureId(closure.getId()).enrollmentId(enrollment.getId())
                .finalCondition(condition).promotionGrade(Grade.of(BigDecimal.valueOf(8))).correlativesOk(true).build());
        entityManager.flush();
    }

    private JsonNode rowOf(JsonNode body, Classroom classroom) {
        for (JsonNode row : body) {
            if (row.get("sectionId").asLong() == classroom.section().getId()) {
                return row;
            }
        }
        throw new AssertionError("section not listed: " + classroom.section().getId());
    }

    @Test
    void sectionWithoutPendingsReportsZeroNullsAndNoResult() throws Exception {
        Classroom classroom = classroomOf("prg1", "7820001");

        JsonNode row = rowOf(bodyOf(getAs(classroom.teacher(), PROGRESS).andExpect(status().isOk())), classroom);

        assertThat(row.get("kind").asText()).isEqualTo("PROGRAM");
        assertThat(row.get("unpublishedGradeCount").asInt()).isZero();
        assertThat(row.get("unpublishedAssessmentName").isNull()).isTrue();
        assertThat(row.get("lastUntakenClassDate").isNull()).isTrue();
        assertThat(row.get("result").isNull()).isTrue();
    }

    @Test
    void unpublishedGradesAreReportedWithTheNearestAssessmentLabel() throws Exception {
        Classroom classroom = classroomOf("prg2", "7820002");
        persistScore(classroom, GradeItemType.TP, 1);
        persistScore(classroom, GradeItemType.EXAM, 2);
        persistScore(classroom, GradeItemType.EXAM, 1);

        JsonNode row = rowOf(bodyOf(getAs(classroom.teacher(), PROGRESS).andExpect(status().isOk())), classroom);

        assertThat(row.get("unpublishedGradeCount").asInt()).isEqualTo(1);
        assertThat(row.get("unpublishedAssessmentName").asText()).isEqualTo("1er parcial");
    }

    @Test
    void publishedGradesAreNotReported() throws Exception {
        Classroom classroom = classroomOf("prg3", "7820003");
        persistScore(classroom, GradeItemType.EXAM, 1);
        publishItem(classroom, GradeItemType.EXAM, 1);

        JsonNode row = rowOf(bodyOf(getAs(classroom.teacher(), PROGRESS).andExpect(status().isOk())), classroom);

        assertThat(row.get("unpublishedGradeCount").asInt()).isZero();
        assertThat(row.get("unpublishedAssessmentName").isNull()).isTrue();
    }

    @Test
    void pastClassesWithoutAttendanceReportTheLastUntakenDate() throws Exception {
        Classroom classroom = classroomOf("prg4", "7820004");
        persistDailySlots(classroom);

        JsonNode row = rowOf(bodyOf(getAs(classroom.teacher(), PROGRESS).andExpect(status().isOk())), classroom);

        assertThat(LocalDate.parse(row.get("lastUntakenClassDate").asText())).isBeforeOrEqualTo(LocalDate.now());
    }

    @Test
    void classesWithARecordedSessionAreNotReported() throws Exception {
        Classroom classroom = classroomOf("prg5", "7820005");
        persistDailySlots(classroom);
        for (int offset = 0; offset <= 22; offset++) {
            ClassSession session = new ClassSession();
            session.setSubjectSection(classroom.section());
            session.setClassDate(LocalDate.now().minusDays(offset));
            session.setStatus(ClassSessionStatus.HELD);
            session.setCreatedBy(classroom.instructor());
            entityManager.persist(session);
        }
        entityManager.flush();

        JsonNode row = rowOf(bodyOf(getAs(classroom.teacher(), PROGRESS).andExpect(status().isOk())), classroom);

        assertThat(row.get("lastUntakenClassDate").isNull()).isTrue();
    }

    @Test
    void sectionWithoutStudentsHasNoUntakenClass() throws Exception {
        Classroom classroom = classroomOf("prg6", "7820006");
        persistDailySlots(classroom);
        classroom.enrollment().setStatus(EnrollmentStatus.WITHDRAWN);
        entityManager.flush();

        JsonNode row = rowOf(bodyOf(getAs(classroom.teacher(), PROGRESS).andExpect(status().isOk())), classroom);

        assertThat(row.get("lastUntakenClassDate").isNull()).isTrue();
    }

    @Test
    void closureRecordReportsTheResultCounts() throws Exception {
        Classroom classroom = classroomOf("prg7", "7820007");
        CommissionClosure closure = persistClosure(classroom, ClosureStatus.TEACHER_CONFIRMED);
        persistSnapshot(closure, classroom.enrollment(), ClosureFinalCondition.PROMOTES);
        persistSnapshot(closure, enroll(classroom, "prg7a"), ClosureFinalCondition.GOES_TO_FINAL);
        persistSnapshot(closure, enroll(classroom, "prg7b"), ClosureFinalCondition.GOES_TO_FINAL);
        persistSnapshot(closure, enroll(classroom, "prg7c"), ClosureFinalCondition.FREE);

        JsonNode result = rowOf(bodyOf(getAs(classroom.teacher(), PROGRESS).andExpect(status().isOk())), classroom).get("result");

        assertThat(result.get("approved").asInt()).isEqualTo(1);
        assertThat(result.get("toFinal").asInt()).isEqualTo(2);
        assertThat(result.get("free").asInt()).isEqualTo(1);
    }

    @Test
    void endedTermSectionReportsOnlyItsResult() throws Exception {
        Classroom classroom = classroomOf("prg8", "7820008");
        persistScore(classroom, GradeItemType.EXAM, 1);
        persistDailySlots(classroom);
        CommissionClosure closure = persistClosure(classroom, ClosureStatus.DRAFT_AVAILABLE);
        persistSnapshot(closure, classroom.enrollment(), ClosureFinalCondition.PROMOTES);
        Term term = classroom.section().getTerm();
        term.setStartDate(LocalDateTime.now().minusDays(200));
        term.setEndDate(LocalDateTime.now().minusDays(1));
        entityManager.flush();

        JsonNode row = rowOf(bodyOf(getAs(classroom.teacher(), PROGRESS).andExpect(status().isOk())), classroom);

        assertThat(row.get("unpublishedGradeCount").asInt()).isZero();
        assertThat(row.get("unpublishedAssessmentName").isNull()).isTrue();
        assertThat(row.get("lastUntakenClassDate").isNull()).isTrue();
        assertThat(row.get("result").get("approved").asInt()).isEqualTo(1);
    }

    @Test
    void closedSectionWithTermInProgressReportsOnlyItsResult() throws Exception {
        Classroom classroom = classroomOf("prg9", "7820009");
        persistScore(classroom, GradeItemType.EXAM, 1);
        persistDailySlots(classroom);
        CommissionClosure closure = persistClosure(classroom, ClosureStatus.CLOSED);
        persistSnapshot(closure, classroom.enrollment(), ClosureFinalCondition.FREE);

        JsonNode row = rowOf(bodyOf(getAs(classroom.teacher(), PROGRESS).andExpect(status().isOk())), classroom);

        assertThat(row.get("unpublishedGradeCount").asInt()).isZero();
        assertThat(row.get("lastUntakenClassDate").isNull()).isTrue();
        assertThat(row.get("result").get("free").asInt()).isEqualTo(1);
    }

    @Test
    void teachersOnlySeeTheirOwnSections() throws Exception {
        Classroom mine = classroomOf("prg10", "7820010");
        Classroom other = classroomOf("prg11", "7820011");
        persistScore(other, GradeItemType.EXAM, 1);

        JsonNode body = bodyOf(getAs(mine.teacher(), PROGRESS).andExpect(status().isOk()));

        assertThat(body).hasSize(1);
        assertThat(body.get(0).get("sectionId").asLong()).isEqualTo(mine.section().getId());
        assertThat(body.get(0).get("unpublishedGradeCount").asInt()).isZero();
    }

    @Test
    void nonTeacherRolesAreForbidden() throws Exception {
        Classroom classroom = classroomOf("prg12", "7820012");

        getAs(classroom.student(), PROGRESS).andExpect(status().isForbidden());
        Person director = persistPerson("prg12.director", "78200127", "DIRECTOR");
        getAs(director, PROGRESS).andExpect(status().isForbidden());
    }
}
