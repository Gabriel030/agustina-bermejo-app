package com.red_escuela.backend.characterization.coursework;

import com.red_escuela.backend.academicstructure.domain.InstructorRole;
import com.red_escuela.backend.academicstructure.dto.ChangeGradePublicationCircuitRequest;
import com.red_escuela.backend.academicstructure.entity.GradePublicationCircuit;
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
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SecretariatGradePublicationCharacterizationTest extends CourseworkCharacterizationSupport {

    private Classroom classroom(String key, String dniBase, boolean secretariat) {
        Classroom classroom = persistClassroom(key, dniBase, persistScheme(2, true, null), null, 10, 10, InstructorRole.LEAD);
        if (secretariat) {
            jdbcTemplate.update("update subject set grade_publication_circuit = 'SECRETARIAT_AUTHORIZATION'");
            entityManager.refresh(classroom.subject());
        }
        return classroom;
    }

    private String sectionPath(Classroom classroom) {
        return "/program-sections/" + classroom.section().getId() + "/grade-items/";
    }

    private String studentGradesPath(Classroom classroom) {
        return "/me/section-enrollments/" + classroom.enrollment().getId() + "/grade-items";
    }

    private ResultActions load(Classroom classroom, int sequence, String score) throws Exception {
        return postJson(classroom.teacher(), "/section-enrollments/" + classroom.enrollment().getId() + "/grade-items",
                new CreateGradeItemRequest(GradeItemType.EXAM, sequence, null, LocalDateTime.of(2026, 6, 1, 10, 0),
                        new BigDecimal(score), null, null, null));
    }

    private ResultActions action(Person actor, Classroom classroom, String name) throws Exception {
        return postJson(actor, sectionPath(classroom) + name, new PublishGradeItemRequest(GradeItemType.EXAM, 1));
    }

    private ResultActions giveBack(Person actor, Classroom classroom, String reason) throws Exception {
        return postJson(actor, sectionPath(classroom) + "return", new ReturnGradeItemRequest(GradeItemType.EXAM, 1, reason));
    }

    private long count(String entity, Classroom classroom) {
        return countRows(entity, "e.sectionId = " + classroom.section().getId());
    }

    @Test
    void directPublishIsRejectedWhenTheSubjectRequiresAuthorization() throws Exception {
        Classroom classroom = classroom("sgp1", "7800001", true);
        load(classroom, 1, "7").andExpect(status().isCreated());

        action(classroom.teacher(), classroom, "publish").andExpect(status().isConflict());

        assertThat(count("SectionGradeItemPublication", classroom)).isZero();
    }

    @Test
    void submitIsRejectedWhenTheSubjectPublishesDirectly() throws Exception {
        Classroom classroom = classroom("sgp2", "7800002", false);
        load(classroom, 1, "7").andExpect(status().isCreated());

        action(classroom.teacher(), classroom, "submit").andExpect(status().isConflict());

        assertThat(count("SectionGradeItemSubmission", classroom)).isZero();
    }

    @Test
    void submittedEvaluationStaysHiddenAndLockedUntilAuthorizedThenPublishes() throws Exception {
        Classroom classroom = classroom("sgp3", "7800003", true);
        Person director = persistPerson("sgp3.director", "78000037", "DIRECTOR");
        load(classroom, 1, "7").andExpect(status().isCreated());

        action(classroom.teacher(), classroom, "submit").andExpect(status().isOk());

        assertThat(count("SectionGradeItemSubmission", classroom)).isEqualTo(1);
        getAs(classroom.student(), studentGradesPath(classroom)).andExpect(jsonPath("$", hasSize(0)));
        getAs(classroom.student(), "/me/notifications?size=100")
                .andExpect(jsonPath("$.items[?(@.type=='GRADES_PUBLISHED')]", hasSize(0)));

        action(director, classroom, "authorize").andExpect(status().isOk());

        assertThat(count("SectionGradeItemSubmission", classroom)).isZero();
        assertThat(count("SectionGradeItemPublication", classroom)).isEqualTo(1);
        getAs(classroom.student(), studentGradesPath(classroom)).andExpect(jsonPath("$", hasSize(1)));
        getAs(classroom.student(), "/me/notifications?size=100")
                .andExpect(jsonPath("$.items[?(@.type=='GRADES_PUBLISHED')]", hasSize(1)));
        assertThat(count("SectionGradeItemSubmissionAudit", classroom)).isEqualTo(2);
    }

    @Test
    void pendingEvaluationCannotBeEditedByTheTeacher() throws Exception {
        Classroom classroom = classroom("sgp8", "7800008", true);
        load(classroom, 1, "7").andExpect(status().isCreated());
        action(classroom.teacher(), classroom, "submit").andExpect(status().isOk());

        load(classroom, 1, "8").andExpect(status().isConflict());
    }

    @Test
    void submittingTwiceIsRejected() throws Exception {
        Classroom classroom = classroom("sgp9", "7800009", true);
        load(classroom, 1, "7").andExpect(status().isCreated());
        action(classroom.teacher(), classroom, "submit").andExpect(status().isOk());

        action(classroom.teacher(), classroom, "submit").andExpect(status().isConflict());
    }

    @Test
    void returnedEvaluationIsEditableAndCanBeSubmittedAgain() throws Exception {
        Classroom classroom = classroom("sgp4", "7800004", true);
        Person director = persistPerson("sgp4.director", "78000047", "DIRECTOR");
        load(classroom, 1, "7").andExpect(status().isCreated());
        action(classroom.teacher(), classroom, "submit").andExpect(status().isOk());

        giveBack(director, classroom, "Revisar la nota").andExpect(status().isNoContent());

        action(director, classroom, "authorize").andExpect(status().isConflict());
        getAs(classroom.student(), studentGradesPath(classroom)).andExpect(jsonPath("$", hasSize(0)));
        action(classroom.teacher(), classroom, "submit").andExpect(status().isOk());
        action(director, classroom, "authorize").andExpect(status().isOk());
        assertThat(count("SectionGradeItemPublication", classroom)).isEqualTo(1);
        assertThat(count("SectionGradeItemSubmissionAudit", classroom)).isEqualTo(4);
    }

    @Test
    void returningRequiresAReasonAndAPendingSubmission() throws Exception {
        Classroom classroom = classroom("sgp5", "7800005", true);
        Person director = persistPerson("sgp5.director", "78000057", "DIRECTOR");
        load(classroom, 1, "7").andExpect(status().isCreated());

        giveBack(director, classroom, "Motivo").andExpect(status().isConflict());
        action(classroom.teacher(), classroom, "submit").andExpect(status().isOk());
        giveBack(director, classroom, " ").andExpect(status().isBadRequest());
    }

    @Test
    void teachersCannotAuthorizeOrReturn() throws Exception {
        Classroom classroom = classroom("sgp6", "7800006", true);
        load(classroom, 1, "7").andExpect(status().isCreated());
        action(classroom.teacher(), classroom, "submit").andExpect(status().isOk());

        action(classroom.teacher(), classroom, "authorize").andExpect(status().isForbidden());
        giveBack(classroom.teacher(), classroom, "Motivo").andExpect(status().isForbidden());

        assertThat(count("SectionGradeItemSubmission", classroom)).isEqualTo(1);
    }

    @Test
    void submittingWithoutLoadedGradesIsRejected() throws Exception {
        Classroom classroom = classroom("sgp7", "7800007", true);

        action(classroom.teacher(), classroom, "submit").andExpect(status().isConflict());

        assertThat(count("SectionGradeItemSubmission", classroom)).isZero();
    }

    @Test
    void gridExposesTheCircuitAndTheSubmissionStateOfEachColumn() throws Exception {
        Classroom classroom = classroom("sgp10", "7800010", true);
        Person director = persistPerson("sgp10.director", "78000107", "DIRECTOR");
        String gridPath = "/program-sections/" + classroom.section().getId() + "/grade-grid";
        load(classroom, 1, "7").andExpect(status().isCreated());

        getAs(classroom.teacher(), gridPath)
                .andExpect(jsonPath("$.gradePublicationCircuit").value("SECRETARIAT_AUTHORIZATION"))
                .andExpect(jsonPath("$.columns[0].submissionStatus").doesNotExist());

        action(classroom.teacher(), classroom, "submit").andExpect(status().isOk());
        getAs(classroom.teacher(), gridPath)
                .andExpect(jsonPath("$.columns[0].submissionStatus").value("PENDING_AUTHORIZATION"));

        giveBack(director, classroom, "Revisar la nota").andExpect(status().isNoContent());
        getAs(classroom.teacher(), gridPath)
                .andExpect(jsonPath("$.columns[0].submissionStatus").value("RETURNED"))
                .andExpect(jsonPath("$.columns[0].returnReason").value("Revisar la nota"))
                .andExpect(jsonPath("$.columns[0].returnedByName").value(director.getName() + " " + director.getLastname()))
                .andExpect(jsonPath("$.columns[0].returnedAt").isNotEmpty());
    }

    @Test
    void directorChangesTheCircuitOfASubjectAndTheGridFollows() throws Exception {
        Classroom classroom = classroom("sgp11", "7800011", false);
        Person director = persistPerson("sgp11.director", "78000117", "DIRECTOR");
        String gridPath = "/program-sections/" + classroom.section().getId() + "/grade-grid";

        putJson(director, "/subjects/" + classroom.subject().getId() + "/grade-publication-circuit",
                new ChangeGradePublicationCircuitRequest(GradePublicationCircuit.SECRETARIAT_AUTHORIZATION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gradePublicationCircuit").value("SECRETARIAT_AUTHORIZATION"));

        getAs(classroom.teacher(), gridPath).andExpect(jsonPath("$.gradePublicationCircuit").value("SECRETARIAT_AUTHORIZATION"));
    }

    private Classroom directorTeacherClassroom(String key, String dniBase) {
        Classroom classroom = classroom(key, dniBase, true);
        classroom.teacher().getRoles().add(roleRepository.findByName("DIRECTOR").orElseThrow());
        entityManager.flush();
        return classroom;
    }

    private void assertPublishedDirectlyBy(Person actor, Classroom classroom) throws Exception {
        assertThat(count("SectionGradeItemSubmission", classroom)).isZero();
        assertThat(count("SectionGradeItemPublication", classroom)).isEqualTo(1);
        assertThat(count("SectionGradeItemSubmissionAudit", classroom)).isEqualTo(1);
        assertThat(countRows("SectionGradeItemSubmissionAudit",
                "e.sectionId = " + classroom.section().getId() + " and e.action = 'PUBLISHED' and e.actorPersonId = " + actor.getId()))
                .isEqualTo(1);
        getAs(classroom.student(), studentGradesPath(classroom)).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void directorWhoLoadsOwnGradesPublishesThroughSubmitWithoutPassingThroughTheInbox() throws Exception {
        Classroom classroom = directorTeacherClassroom("sgp12", "7800012");
        load(classroom, 1, "7").andExpect(status().isCreated());

        action(classroom.teacher(), classroom, "submit").andExpect(status().isOk());

        assertPublishedDirectlyBy(classroom.teacher(), classroom);
    }
}
