package com.red_escuela.backend.characterization.coursework;

import com.red_escuela.backend.academicstructure.domain.InstructorRole;
import com.red_escuela.backend.evaluation.dto.CreateGradeItemRequest;
import com.red_escuela.backend.evaluation.dto.PublishGradeItemRequest;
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

class DirectGradePublicationCharacterizationTest extends CourseworkCharacterizationSupport {

    private Classroom classroom(String key, String dniBase) {
        return persistClassroom(key, dniBase, persistScheme(2, true, null), null, 10, 10, InstructorRole.LEAD);
    }

    private String sectionPath(Classroom classroom) {
        return "/program-sections/" + classroom.section().getId();
    }

    private String studentGradesPath(Classroom classroom) {
        return "/me/section-enrollments/" + classroom.enrollment().getId() + "/grade-items";
    }

    private ResultActions load(Classroom classroom, GradeItemType type, int sequence, String score) throws Exception {
        return postJson(classroom.teacher(), "/section-enrollments/" + classroom.enrollment().getId() + "/grade-items",
                new CreateGradeItemRequest(type, sequence, null, LocalDateTime.of(2026, 6, 1, 10, 0),
                        new BigDecimal(score), null,
                        type == GradeItemType.FINAL ? examBoardIdForFinal(classroom) : null,
                        type == GradeItemType.FINAL ? "Correccion del acta" : null));
    }

    private ResultActions publish(Person actor, Classroom classroom, GradeItemType type, int sequence) throws Exception {
        return postJson(actor, sectionPath(classroom) + "/grade-items/publish", new PublishGradeItemRequest(type, sequence));
    }

    private int publicationRows(Classroom classroom) {
        return (int) countRows("SectionGradeItemPublication", "e.sectionId = " + classroom.section().getId());
    }

    @Test
    void teacherPublishesAndOnlyThenTheStudentSeesTheGradeAndIsNotifiedOnce() throws Exception {
        Classroom classroom = classroom("dpc1", "7700001");
        load(classroom, GradeItemType.EXAM, 1, "7").andExpect(status().isCreated());

        getAs(classroom.student(), studentGradesPath(classroom)).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        getAs(classroom.student(), "/me/notifications?size=100")
                .andExpect(jsonPath("$.items[?(@.type=='GRADES_PUBLISHED')]", hasSize(0)));

        publish(classroom.teacher(), classroom, GradeItemType.EXAM, 1)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gradeCount").value(1))
                .andExpect(jsonPath("$.studentCount").value(1));

        getAs(classroom.student(), studentGradesPath(classroom))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].type").value("EXAM"))
                .andExpect(jsonPath("$[0].score").value(7.0));
        getAs(classroom.student(), "/me/notifications?size=100")
                .andExpect(jsonPath("$.items[?(@.type=='GRADES_PUBLISHED')]", hasSize(1)));
        assertThat(publicationRows(classroom)).isEqualTo(1);
    }

    @Test
    void publishingTheSameEvaluationTwiceIsRejectedAndKeepsASinglePublication() throws Exception {
        Classroom classroom = classroom("dpc2", "7700002");
        load(classroom, GradeItemType.EXAM, 1, "7").andExpect(status().isCreated());
        publish(classroom.teacher(), classroom, GradeItemType.EXAM, 1).andExpect(status().isOk());
        getAs(classroom.student(), "/me/notifications?size=100")
                .andExpect(jsonPath("$.items[?(@.type=='GRADES_PUBLISHED')]", hasSize(1)));

        publish(classroom.teacher(), classroom, GradeItemType.EXAM, 1).andExpect(status().isConflict());

        assertThat(publicationRows(classroom)).isEqualTo(1);
    }

    @Test
    void publishingAnEvaluationWithoutLoadedGradesIsRejectedAndStoresNothing() throws Exception {
        Classroom classroom = classroom("dpc3", "7700003");

        publish(classroom.teacher(), classroom, GradeItemType.EXAM, 1).andExpect(status().isConflict());

        assertThat(publicationRows(classroom)).isZero();
    }

    @Test
    void eachEvaluationIsPublishedIndependentlyOfTheOthers() throws Exception {
        Classroom classroom = classroom("dpc4", "7700004");
        load(classroom, GradeItemType.EXAM, 1, "7").andExpect(status().isCreated());
        load(classroom, GradeItemType.EXAM, 2, "5").andExpect(status().isCreated());

        publish(classroom.teacher(), classroom, GradeItemType.EXAM, 2).andExpect(status().isOk());

        getAs(classroom.student(), studentGradesPath(classroom))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].sequenceNumber").value(2));
    }

    @Test
    void finalGradesCannotBePublishedByItemAndAreVisibleToTheStudentWithoutPublication() throws Exception {
        Classroom classroom = classroom("dpc5", "7700005");
        load(classroom, GradeItemType.EXAM, 1, "6").andExpect(status().isCreated());
        load(classroom, GradeItemType.EXAM, 2, "6").andExpect(status().isCreated());
        publish(classroom.teacher(), classroom, GradeItemType.EXAM, 1).andExpect(status().isOk());
        publish(classroom.teacher(), classroom, GradeItemType.EXAM, 2).andExpect(status().isOk());
        load(classroom, GradeItemType.FINAL, 1, "8").andExpect(status().isCreated());

        publish(classroom.teacher(), classroom, GradeItemType.FINAL, 1).andExpect(status().isBadRequest());

        getAs(classroom.student(), studentGradesPath(classroom))
                .andExpect(jsonPath("$[?(@.type=='FINAL')]", hasSize(1)));
        assertThat(countRows("SectionGradeItemPublication",
                "e.sectionId = " + classroom.section().getId()
                        + " and e.gradeItemType = com.red_escuela.backend.evaluation.entity.GradeItemType.FINAL")).isZero();
    }

    @Test
    void aTeacherWhoDoesNotTeachTheSectionCannotPublishIt() throws Exception {
        Classroom classroom = classroom("dpc6", "7700006");
        load(classroom, GradeItemType.EXAM, 1, "7").andExpect(status().isCreated());
        Person otherTeacher = persistPerson("dpc6.other", "77000067", "DOCENTE");
        persistInstructor(otherTeacher);

        publish(otherTeacher, classroom, GradeItemType.EXAM, 1).andExpect(status().isNotFound());

        getAs(classroom.student(), studentGradesPath(classroom)).andExpect(jsonPath("$", hasSize(0)));
        assertThat(publicationRows(classroom)).isZero();
    }

    @Test
    void roleWithoutThePublishPermissionIsForbidden() throws Exception {
        Classroom classroom = classroom("dpc7", "7700007");
        load(classroom, GradeItemType.EXAM, 1, "7").andExpect(status().isCreated());
        Person preceptor = persistPerson("dpc7.preceptor", "77000077", "PRECEPTOR");

        publish(preceptor, classroom, GradeItemType.EXAM, 1).andExpect(status().isForbidden());
        publish(classroom.student(), classroom, GradeItemType.EXAM, 1).andExpect(status().isForbidden());

        assertThat(publicationRows(classroom)).isZero();
    }
}
