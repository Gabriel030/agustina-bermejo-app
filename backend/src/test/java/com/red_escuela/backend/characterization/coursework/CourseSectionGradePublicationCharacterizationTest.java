package com.red_escuela.backend.characterization.coursework;

import com.red_escuela.backend.evaluation.dto.CreateGradeItemRequest;
import com.red_escuela.backend.evaluation.dto.PublishGradeItemRequest;
import com.red_escuela.backend.evaluation.dto.ReturnGradeItemRequest;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.identity.entity.Person;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CourseSectionGradePublicationCharacterizationTest extends CourseworkCharacterizationSupport {

    private CourseClassroom classroom(String key, String dniBase, boolean secretariat) {
        CourseClassroom classroom = courseClassroom(key, dniBase, persistScheme(1, false, null));
        if (secretariat) {
            jdbcTemplate.update("update course_subject set grade_publication_circuit = 'SECRETARIAT_AUTHORIZATION'");
            entityManager.refresh(classroom.section().getCourseSubject());
        }
        return classroom;
    }

    private String sectionPath(CourseClassroom classroom) {
        return "/course-sections/" + classroom.section().getId() + "/grade-items/";
    }

    private ResultActions load(CourseClassroom classroom) throws Exception {
        return postJson(classroom.teacher(), "/course-section-enrollments/" + classroom.enrollment().getId() + "/grade-items",
                new CreateGradeItemRequest(GradeItemType.EXAM, 1, null, LocalDateTime.of(2026, 6, 1, 10, 0),
                        new BigDecimal("7"), null, null, null));
    }

    private ResultActions action(Person actor, CourseClassroom classroom, String name) throws Exception {
        return postJson(actor, sectionPath(classroom) + name, new PublishGradeItemRequest(GradeItemType.EXAM, 1));
    }

    private ResultActions giveBack(Person actor, CourseClassroom classroom, String reason) throws Exception {
        return postJson(actor, sectionPath(classroom) + "return", new ReturnGradeItemRequest(GradeItemType.EXAM, 1, reason));
    }

    private long count(String entity, CourseClassroom classroom) {
        return countRows(entity, "e.sectionId = " + classroom.section().getId());
    }

    private String gridPath(CourseClassroom classroom) {
        return "/course-sections/" + classroom.section().getId() + "/grade-grid";
    }

    @Test
    void directPublishIsRejectedWhenTheCourseSubjectRequiresAuthorization() throws Exception {
        CourseClassroom classroom = classroom("csgp1", "7900001", true);
        load(classroom).andExpect(status().isCreated());

        action(classroom.teacher(), classroom, "publish").andExpect(status().isConflict());

        assertThat(count("SectionGradeItemPublication", classroom)).isZero();
    }

    @Test
    void submitIsRejectedWhenTheCourseSubjectPublishesDirectly() throws Exception {
        CourseClassroom classroom = classroom("csgp2", "7900002", false);
        load(classroom).andExpect(status().isCreated());

        action(classroom.teacher(), classroom, "submit").andExpect(status().isConflict());

        assertThat(count("SectionGradeItemSubmission", classroom)).isZero();
    }

    @Test
    void submittedEvaluationIsPendingUntilTheDirectorAuthorizesAndThenPublishes() throws Exception {
        CourseClassroom classroom = classroom("csgp3", "7900003", true);
        Person director = persistPerson("csgp3.director", "79000037", "DIRECTOR");
        load(classroom).andExpect(status().isCreated());

        action(classroom.teacher(), classroom, "submit").andExpect(status().isOk());

        getAs(classroom.teacher(), gridPath(classroom))
                .andExpect(jsonPath("$.gradePublicationCircuit").value("SECRETARIAT_AUTHORIZATION"))
                .andExpect(jsonPath("$.columns[0].submissionStatus").value("PENDING_AUTHORIZATION"));

        action(director, classroom, "authorize").andExpect(status().isOk());

        assertThat(count("SectionGradeItemSubmission", classroom)).isZero();
        assertThat(count("SectionGradeItemPublication", classroom)).isEqualTo(1);
    }

    @Test
    void returnedEvaluationShowsReasonAuthorAndDateAndCanBeSubmittedAgain() throws Exception {
        CourseClassroom classroom = classroom("csgp4", "7900004", true);
        Person director = persistPerson("csgp4.director", "79000047", "DIRECTOR");
        load(classroom).andExpect(status().isCreated());
        action(classroom.teacher(), classroom, "submit").andExpect(status().isOk());

        giveBack(director, classroom, "Revisar la nota").andExpect(status().isNoContent());

        getAs(classroom.teacher(), gridPath(classroom))
                .andExpect(jsonPath("$.columns[0].submissionStatus").value("RETURNED"))
                .andExpect(jsonPath("$.columns[0].returnReason").value("Revisar la nota"))
                .andExpect(jsonPath("$.columns[0].returnedByName").value(director.getName() + " " + director.getLastname()))
                .andExpect(jsonPath("$.columns[0].returnedAt").isNotEmpty());
        action(classroom.teacher(), classroom, "submit").andExpect(status().isOk());
        getAs(classroom.teacher(), gridPath(classroom))
                .andExpect(jsonPath("$.columns[0].submissionStatus").value("PENDING_AUTHORIZATION"))
                .andExpect(jsonPath("$.columns[0].returnedByName").doesNotExist());
    }

    @Test
    void teachersCannotAuthorizeOrReturnInACourseSection() throws Exception {
        CourseClassroom classroom = classroom("csgp5", "7900005", true);
        load(classroom).andExpect(status().isCreated());
        action(classroom.teacher(), classroom, "submit").andExpect(status().isOk());

        action(classroom.teacher(), classroom, "authorize").andExpect(status().isForbidden());
        giveBack(classroom.teacher(), classroom, "No").andExpect(status().isForbidden());
    }
}
