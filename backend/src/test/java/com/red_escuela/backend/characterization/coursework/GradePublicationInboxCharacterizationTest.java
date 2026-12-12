package com.red_escuela.backend.characterization.coursework;

import com.red_escuela.backend.academicstructure.domain.InstructorRole;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.evaluation.dto.AuthorizeGradeItemsRequest;
import com.red_escuela.backend.evaluation.dto.CreateGradeItemRequest;
import com.red_escuela.backend.evaluation.dto.GradePublicationSlotRequest;
import com.red_escuela.backend.evaluation.dto.PublishGradeItemRequest;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.identity.entity.Person;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GradePublicationInboxCharacterizationTest extends CourseworkCharacterizationSupport {

    private Classroom classroom(String key, String dniBase, boolean secretariat) {
        Classroom classroom = persistClassroom(key, dniBase, persistScheme(2, true, null), null, 10, 10, InstructorRole.LEAD);
        if (secretariat) {
            jdbcTemplate.update("update subject set grade_publication_circuit = 'SECRETARIAT_AUTHORIZATION'");
            entityManager.refresh(classroom.subject());
        }
        return classroom;
    }

    private void loadAndSubmit(Classroom classroom, int sequence, String score) throws Exception {
        postJson(classroom.teacher(), "/section-enrollments/" + classroom.enrollment().getId() + "/grade-items",
                new CreateGradeItemRequest(GradeItemType.EXAM, sequence, null, LocalDateTime.of(2026, 6, 1, 10, 0),
                        new BigDecimal(score), null, null, null)).andExpect(status().isCreated());
        postJson(classroom.teacher(), "/program-sections/" + classroom.section().getId() + "/grade-items/submit",
                new PublishGradeItemRequest(GradeItemType.EXAM, sequence)).andExpect(status().isOk());
    }

    private GradePublicationSlotRequest slot(Classroom classroom, int sequence) {
        return new GradePublicationSlotRequest(SectionKind.PROGRAM, classroom.section().getId(), GradeItemType.EXAM, sequence);
    }

    private ResultActions authorizeAll(Person actor, GradePublicationSlotRequest... slots) throws Exception {
        return postJson(actor, "/grade-publication/inbox/authorize", new AuthorizeGradeItemsRequest(List.of(slots)));
    }

    @Test
    void inboxListsPendingEvaluationsWithTheirGradeCountAndTheSubmitter() throws Exception {
        Classroom classroom = classroom("gpi1", "7900001", true);
        Person director = persistPerson("gpi1.director", "79000017", "DIRECTOR");
        loadAndSubmit(classroom, 1, "7");

        getAs(director, "/grade-publication/inbox")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].sectionId").value(classroom.section().getId()))
                .andExpect(jsonPath("$[0].gradeType").value("EXAM"))
                .andExpect(jsonPath("$[0].sequenceNumber").value(1))
                .andExpect(jsonPath("$[0].gradeCount").value(1))
                .andExpect(jsonPath("$[0].submittedById").value(classroom.teacher().getId()));
        getAs(director, "/grade-publication/inbox/summary")
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.pendingCount").value(1));
    }

    @Test
    void inboxFiltersBySubmitterAndByText() throws Exception {
        Classroom classroom = classroom("gpi2", "7900002", true);
        Person director = persistPerson("gpi2.director", "79000027", "DIRECTOR");
        loadAndSubmit(classroom, 1, "7");

        getAs(director, "/grade-publication/inbox?submittedById=" + classroom.teacher().getId())
                .andExpect(jsonPath("$", hasSize(1)));
        getAs(director, "/grade-publication/inbox?submittedById=" + director.getId())
                .andExpect(jsonPath("$", hasSize(0)));
        getAs(director, "/grade-publication/inbox?query=Materia gpi2").andExpect(jsonPath("$", hasSize(1)));
        getAs(director, "/grade-publication/inbox?query=no-existe").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void detailShowsTheLoadedGradesBeforePublishing() throws Exception {
        Classroom classroom = classroom("gpi3", "7900003", true);
        Person director = persistPerson("gpi3.director", "79000037", "DIRECTOR");
        loadAndSubmit(classroom, 1, "7");

        getAs(director, "/grade-publication/inbox/detail?sectionKind=PROGRAM&sectionId=" + classroom.section().getId()
                + "&gradeType=EXAM&sequenceNumber=1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].score").value("7.00"));
    }

    @Test
    void authorizingSeveralRowsPublishesAllOfThemAndEmptiesTheInbox() throws Exception {
        Classroom classroom = classroom("gpi4", "7900004", true);
        Person director = persistPerson("gpi4.director", "79000047", "DIRECTOR");
        loadAndSubmit(classroom, 1, "7");
        loadAndSubmit(classroom, 2, "5");

        authorizeAll(director, slot(classroom, 1), slot(classroom, 2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slotCount").value(2))
                .andExpect(jsonPath("$.gradeCount").value(2));

        getAs(director, "/grade-publication/inbox").andExpect(jsonPath("$", hasSize(0)));
        getAs(classroom.student(), "/me/section-enrollments/" + classroom.enrollment().getId() + "/grade-items")
                .andExpect(jsonPath("$", hasSize(2)));
        assertThat(countRows("SectionGradeItemPublication", "e.sectionId = " + classroom.section().getId())).isEqualTo(2);
    }

    @Test
    void historyShowsWhoSubmittedAndWhoPublished() throws Exception {
        Classroom classroom = classroom("gpi5", "7900005", true);
        Person director = persistPerson("gpi5.director", "79000057", "DIRECTOR");
        loadAndSubmit(classroom, 1, "7");
        authorizeAll(director, slot(classroom, 1)).andExpect(status().isOk());

        getAs(director, "/grade-publication/inbox/history?sectionKind=PROGRAM&sectionId=" + classroom.section().getId()
                + "&gradeType=EXAM&sequenceNumber=1")
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].action").value("SUBMITTED"))
                .andExpect(jsonPath("$[0].actorPersonId").value(classroom.teacher().getId()))
                .andExpect(jsonPath("$[1].action").value("PUBLISHED"))
                .andExpect(jsonPath("$[1].actorPersonId").value(director.getId()));
    }

    @Test
    void inboxIsDisabledWhenNoSubjectUsesAuthorization() throws Exception {
        classroom("gpi6", "7900006", false);
        Person director = persistPerson("gpi6.director", "79000067", "DIRECTOR");

        getAs(director, "/grade-publication/inbox/summary")
                .andExpect(jsonPath("$.enabled").value(false))
                .andExpect(jsonPath("$.pendingCount").value(0));
    }

    @Test
    void teachersPreceptorsAndStudentsCannotOpenTheInboxOrAuthorizeFromIt() throws Exception {
        Classroom classroom = classroom("gpi7", "7900007", true);
        Person preceptor = persistPerson("gpi7.preceptor", "79000077", "PRECEPTOR");
        loadAndSubmit(classroom, 1, "7");

        getAs(classroom.teacher(), "/grade-publication/inbox").andExpect(status().isForbidden());
        getAs(preceptor, "/grade-publication/inbox").andExpect(status().isForbidden());
        getAs(classroom.student(), "/grade-publication/inbox/summary").andExpect(status().isForbidden());
        authorizeAll(classroom.teacher(), slot(classroom, 1)).andExpect(status().isForbidden());
        assertThat(countRows("SectionGradeItemSubmission", "e.sectionId = " + classroom.section().getId())).isEqualTo(1);
    }
}
