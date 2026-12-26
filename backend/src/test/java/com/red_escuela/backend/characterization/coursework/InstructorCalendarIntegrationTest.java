package com.red_escuela.backend.characterization.coursework;

import com.red_escuela.backend.academicstructure.domain.HolidayType;
import com.red_escuela.backend.academicstructure.domain.InstructorRole;
import com.red_escuela.backend.academicstructure.entity.Holiday;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.academicstructure.entity.SectionScheduleSlot;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.SubjectSectionInstructor;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardInstructor;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistration;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistrationStatus;
import com.red_escuela.backend.evaluation.entity.ExamBoardStatus;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.domain.StatusType;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class InstructorCalendarIntegrationTest extends CourseworkCharacterizationSupport {

    private static final LocalDate FROM = LocalDate.now().plusDays(1);
    private static final LocalDate TO = FROM.plusDays(27);
    private static final String RANGE = "?from=" + FROM + "&to=" + TO;

    private Classroom classroom(String key, String dniBase, InstructorRole role) {
        Classroom classroom = persistClassroom(key, dniBase, persistScheme(2, true, null),
                Percentage.ofPoints(new BigDecimal("25")), 10, 10, role);
        Term term = classroom.section().getTerm();
        term.setStartDate(LocalDate.now().minusDays(30).atStartOfDay());
        term.setEndDate(LocalDate.now().plusDays(60).atTime(23, 59));
        entityManager.flush();
        return classroom;
    }

    private void clearHolidaysInRange() {
        jdbcTemplate.update("delete from holiday where date between ? and ?", Date.valueOf(FROM.minusDays(1)),
                Date.valueOf(TO.plusDays(1)));
    }

    private void addHoliday(LocalDate date, String name) {
        Holiday holiday = new Holiday();
        holiday.setDate(date);
        holiday.setName(name);
        holiday.setType(HolidayType.NATIONAL);
        entityManager.persist(holiday);
        entityManager.flush();
    }

    private void addTuesdayAndThursdaySlots(SubjectSection section) {
        addSlots(section, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY);
    }

    private void addSlots(SubjectSection section, DayOfWeek... days) {
        for (DayOfWeek day : days) {
            com.red_escuela.backend.academicstructure.entity.Classroom room =
                    new com.red_escuela.backend.academicstructure.entity.Classroom();
            room.setName("Aula " + section.getId() + " " + day);
            room.setCapacity(30);
            entityManager.persist(room);
            SectionScheduleSlot slot = new SectionScheduleSlot();
            slot.setSubjectSection(section);
            slot.setClassroom(room);
            slot.setDayOfWeek(day);
            slot.setStartTime(LocalTime.of(18, 0));
            slot.setEndTime(LocalTime.of(20, 0));
            entityManager.persist(slot);
        }
        entityManager.flush();
    }

    private List<String> expectedClassIds(SubjectSection section) {
        return expectedClassIds(section, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY);
    }

    private List<String> expectedClassIds(SubjectSection section, DayOfWeek first, DayOfWeek second) {
        List<String> ids = new ArrayList<>();
        for (LocalDate day = FROM; !day.isAfter(TO); day = day.plusDays(1)) {
            if (day.getDayOfWeek() == first || day.getDayOfWeek() == second) {
                ids.add("class-program-" + section.getId() + "-" + day + "-18:00");
            }
        }
        return ids;
    }

    private JsonNode bodyFor(Person actor, String query) throws Exception {
        entityManager.clear();
        return bodyOf(getAs(actor, "/me/calendar" + query).andExpect(status().isOk()));
    }

    private List<String> idsOf(JsonNode events) {
        List<String> ids = new ArrayList<>();
        events.forEach(event -> ids.add(event.get("id").asString()));
        return ids;
    }

    private List<String> idsOfType(JsonNode events, String type) {
        List<String> ids = new ArrayList<>();
        events.forEach(event -> {
            if (type.equals(event.get("type").asString())) {
                ids.add(event.get("id").asString());
            }
        });
        return ids;
    }

    private ExamBoard persistBoard(Classroom classroom, LocalDateTime examDate, ExamBoardStatus boardStatus) {
        ExamBoard board = new ExamBoard();
        board.setSubject(classroom.subject());
        board.setTerm(classroom.section().getTerm());
        board.setExamDate(examDate);
        board.setStatus(boardStatus);
        board.setClassroom("Aula Magna");
        entityManager.persist(board);
        entityManager.flush();
        return board;
    }

    private void addToTribunal(ExamBoard board, Instructor instructor) {
        ExamBoardInstructor tribunal = new ExamBoardInstructor();
        tribunal.setExamBoard(board);
        tribunal.setInstructor(instructor);
        entityManager.persist(tribunal);
        entityManager.flush();
    }

    private void register(ExamBoard board, Classroom classroom) {
        ExamBoardRegistration registration = new ExamBoardRegistration();
        registration.setExamBoard(board);
        registration.setProgramSubjectSectionEnrollment(classroom.enrollment());
        registration.setStatus(ExamBoardRegistrationStatus.REGISTERED);
        registration.setRegisteredAt(LocalDateTime.now());
        entityManager.persist(registration);
        entityManager.flush();
    }

    private void assign(SubjectSection section, Instructor instructor, InstructorRole role) {
        SubjectSectionInstructor assignment = new SubjectSectionInstructor();
        assignment.setSection(section);
        assignment.setInstructor(instructor);
        assignment.setRole(role);
        entityManager.persist(assignment);
        entityManager.flush();
    }

    @Test
    void leadInstructorSeesTuesdayAndThursdayClassesWithoutHolidaysNorCanceledOnesHidden() throws Exception {
        clearHolidaysInRange();
        Classroom classroom = classroom("icl", "7720001", InstructorRole.LEAD);
        addTuesdayAndThursdaySlots(classroom.section());
        List<String> expected = expectedClassIds(classroom.section());
        LocalDate holidayDay = FROM.plusDays(1);
        while (holidayDay.getDayOfWeek() != DayOfWeek.TUESDAY) {
            holidayDay = holidayDay.plusDays(1);
        }
        addHoliday(holidayDay, "Feriado docente");
        String holidayClassId = "class-program-" + classroom.section().getId() + "-" + holidayDay + "-18:00";

        JsonNode body = bodyFor(classroom.teacher(), RANGE);

        List<String> expectedWithoutHoliday = new ArrayList<>(expected);
        expectedWithoutHoliday.remove(holidayClassId);
        assertThat(idsOfType(body.get("events"), "CLASS")).containsExactlyElementsOf(expectedWithoutHoliday);
        assertThat(idsOfType(body.get("events"), "HOLIDAY")).containsExactly("holiday-" + holidayDay);
        assertThat(body.get("hasActiveEnrollments").asBoolean()).isTrue();
    }

    @Test
    void instructorSeesTheEvaluationConfigDeadlineOfTheirActiveSectionAsDueDate() throws Exception {
        clearHolidaysInRange();
        Classroom classroom = classroom("icp", "7720010", InstructorRole.LEAD);
        classroom.section().getTerm().setStartDate(FROM.minusDays(10).atStartOfDay());
        entityManager.flush();

        JsonNode body = bodyFor(classroom.teacher(), RANGE);

        assertThat(idsOfType(body.get("events"), "DUE_DATE"))
                .containsExactly("evaluation-config-deadline-program-" + classroom.section().getId());
        assertThat(body.get("events").findValuesAsString("date")).contains(FROM.plusDays(5).toString());
        assertThat(body.get("events").findValuesAsString("title"))
                .contains("Plazo para configurar las evaluaciones de " + classroom.subject().getName());
    }

    @Test
    void inactiveSectionProducesNoEvaluationConfigDeadline() throws Exception {
        clearHolidaysInRange();
        Classroom classroom = classroom("icq", "7720011", InstructorRole.LEAD);
        classroom.section().getTerm().setStartDate(FROM.minusDays(10).atStartOfDay());
        classroom.section().setStatus(StatusType.INACTIVE);
        entityManager.flush();

        JsonNode body = bodyFor(classroom.teacher(), RANGE);

        assertThat(idsOfType(body.get("events"), "DUE_DATE")).isEmpty();
    }

    @Test
    void assistantInstructorSeesTheClassesOfTheSectionLikeTheLead() throws Exception {
        clearHolidaysInRange();
        Classroom classroom = classroom("ica", "7720002", InstructorRole.ASSISTANT);
        addTuesdayAndThursdaySlots(classroom.section());

        JsonNode body = bodyFor(classroom.teacher(), RANGE);

        assertThat(idsOfType(body.get("events"), "CLASS")).containsExactlyElementsOf(expectedClassIds(classroom.section()));
    }

    @Test
    void inactiveSectionAndSectionOutsideItsTermProduceNoClasses() throws Exception {
        clearHolidaysInRange();
        Classroom inactive = classroom("icc", "7720003", InstructorRole.LEAD);
        addTuesdayAndThursdaySlots(inactive.section());
        inactive.section().setStatus(StatusType.INACTIVE);
        Classroom outside = classroom("icd", "7720004", InstructorRole.LEAD);
        addTuesdayAndThursdaySlots(outside.section());
        outside.section().getTerm().setStartDate(LocalDate.now().minusDays(200).atStartOfDay());
        outside.section().getTerm().setEndDate(LocalDate.now().minusDays(100).atTime(23, 59));
        entityManager.flush();

        JsonNode inactiveBody = bodyFor(inactive.teacher(), RANGE);
        JsonNode outsideBody = bodyFor(outside.teacher(), RANGE);

        assertThat(idsOfType(inactiveBody.get("events"), "CLASS")).isEmpty();
        assertThat(inactiveBody.get("hasActiveEnrollments").asBoolean()).isFalse();
        assertThat(idsOfType(outsideBody.get("events"), "CLASS")).isEmpty();
    }

    @Test
    void instructorSeesTheExamBoardsOfTheirTribunalAndNoOthers() throws Exception {
        clearHolidaysInRange();
        Classroom classroom = classroom("icm", "7720005", InstructorRole.LEAD);
        Classroom other = classroom("icn", "7720006", InstructorRole.LEAD);
        ExamBoard mine = persistBoard(classroom, FROM.plusDays(3).atTime(10, 30), ExamBoardStatus.SCHEDULED);
        addToTribunal(mine, classroom.instructor());
        ExamBoard notMine = persistBoard(other, FROM.plusDays(4).atTime(10, 30), ExamBoardStatus.SCHEDULED);
        addToTribunal(notMine, other.instructor());

        JsonNode body = bodyFor(classroom.teacher(), RANGE);

        JsonNode board = body.get("events").get(0);
        assertThat(idsOfType(body.get("events"), "EXAM_BOARD")).containsExactly("exam-" + mine.getId());
        assertThat(board.get("date").asString()).isEqualTo(FROM.plusDays(3).toString());
        assertThat(board.get("startTime").asString()).isEqualTo("10:30");
        assertThat(board.get("subjectName").asString()).isEqualTo(classroom.subject().getName());
        assertThat(board.get("status").asString()).isEqualTo("SCHEDULED");
    }

    @Test
    void instructorWithoutSectionsNorBoardsGetsOnlyHolidaysAndNoActiveEnrollments() throws Exception {
        clearHolidaysInRange();
        addHoliday(FROM.plusDays(2), "Feriado vacío");
        Person person = persistPerson("icv.teacher", "7720007", "DOCENTE");
        persistInstructor(person);
        entityManager.flush();

        JsonNode body = bodyFor(person, RANGE);

        assertThat(idsOf(body.get("events"))).containsExactly("holiday-" + FROM.plusDays(2));
        assertThat(body.get("hasActiveEnrollments").asBoolean()).isFalse();
    }

    @Test
    void instructorIdSentByTheClientIsIgnored() throws Exception {
        clearHolidaysInRange();
        Classroom mine = classroom("ici", "7720008", InstructorRole.LEAD);
        Classroom other = classroom("icj", "7720009", InstructorRole.LEAD);
        addTuesdayAndThursdaySlots(mine.section());
        addTuesdayAndThursdaySlots(other.section());

        JsonNode body = bodyFor(mine.teacher(), RANGE + "&instructorId=" + other.instructor().getId()
                + "&studentId=" + other.programEnrollment().getStudent().getId());

        assertThat(idsOfType(body.get("events"), "CLASS")).containsExactlyElementsOf(expectedClassIds(mine.section()));
    }

    @Test
    void personWithStudentAndInstructorProfilesSeesBothCalendarsWithoutDuplicates() throws Exception {
        clearHolidaysInRange();
        addHoliday(FROM.plusDays(2), "Feriado doble");
        Classroom studying = classroom("icb", "7720010", InstructorRole.LEAD);
        Classroom teaching = classroom("ice", "7720011", InstructorRole.LEAD);
        addTuesdayAndThursdaySlots(studying.section());
        addSlots(teaching.section(), DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY);
        Person both = studying.student();
        Instructor bothAsInstructor = persistInstructor(both);
        assign(teaching.section(), bothAsInstructor, InstructorRole.ASSISTANT);
        assign(studying.section(), bothAsInstructor, InstructorRole.ASSISTANT);
        ExamBoard shared = persistBoard(studying, FROM.plusDays(5).atTime(9, 0), ExamBoardStatus.SCHEDULED);
        register(shared, studying);
        addToTribunal(shared, bothAsInstructor);
        ExamBoard taught = persistBoard(teaching, FROM.plusDays(6).atTime(9, 0), ExamBoardStatus.SCHEDULED);
        addToTribunal(taught, bothAsInstructor);

        JsonNode body = bodyFor(both, RANGE);

        List<String> ids = idsOf(body.get("events"));
        assertThat(ids).doesNotHaveDuplicates();
        List<String> expectedClasses = new ArrayList<>(expectedClassIds(studying.section()));
        expectedClasses.addAll(expectedClassIds(teaching.section(), DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY));
        String holidayMarker = "-" + FROM.plusDays(2) + "-";
        expectedClasses.removeIf(classId -> classId.contains(holidayMarker));
        assertThat(idsOfType(body.get("events"), "CLASS")).containsExactlyInAnyOrderElementsOf(expectedClasses);
        assertThat(idsOfType(body.get("events"), "EXAM_BOARD"))
                .containsExactlyInAnyOrder("exam-" + shared.getId(), "exam-" + taught.getId());
        assertThat(idsOfType(body.get("events"), "HOLIDAY")).containsExactly("holiday-" + FROM.plusDays(2));
    }
}
