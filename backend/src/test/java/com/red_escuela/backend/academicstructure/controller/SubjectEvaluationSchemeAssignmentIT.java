package com.red_escuela.backend.academicstructure.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.dto.AssignEvaluationSchemeToSubjectsRequest;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.characterization.coursework.CourseworkCharacterizationSupport;
import com.red_escuela.backend.evaluation.entity.ClosureStatus;
import com.red_escuela.backend.evaluation.entity.CommissionClosure;
import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.evaluation.entity.GradeItem;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditLogEntry;
import com.red_escuela.backend.shared.audit.AuditLogRepository;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.shared.domain.StatusType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class SubjectEvaluationSchemeAssignmentIT extends CourseworkCharacterizationSupport {

    private static final String ASSIGNMENTS = "/subjects/evaluation-scheme-assignments";

    @Autowired
    private AuditLogRepository auditLogRepository;

    private Classroom subjectWithSection(String key, String dni, EvaluationScheme currentScheme) {
        Classroom classroom = persistClassroom(key, dni, null, null, 10, 10,
                com.red_escuela.backend.academicstructure.domain.InstructorRole.LEAD);
        classroom.subject().setEvaluationSchemeId(currentScheme.getId());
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

    private void closeSectionOf(Classroom classroom) {
        CommissionClosure closure = CommissionClosure.builder().sectionKind(SectionKind.PROGRAM)
                .sectionId(classroom.section().getId()).status(ClosureStatus.DRAFT_AVAILABLE).lockVersion(0L).build();
        closure.closeAutomatically(LocalDateTime.now(), "ACTA-" + classroom.section().getId());
        entityManager.persist(closure);
        entityManager.flush();
    }

    private ResultActions send(String path, String role, List<Long> subjectIds, Long schemeId) throws Exception {
        Person caller = persistPerson("caller." + role.toLowerCase() + System.nanoTime(), String.valueOf(System.nanoTime()), role);
        String token = jwtService.generateAccessToken(caller);
        String body = objectMapper.writeValueAsString(new AssignEvaluationSchemeToSubjectsRequest(subjectIds, schemeId));
        return mockMvc.perform(post(path).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private Long storedSchemeOf(Subject subject) {
        entityManager.flush();
        entityManager.refresh(subject);
        return subject.getEvaluationSchemeId();
    }

    @Test
    void previewMarksSubjectWithMoreLoadedExamsThanNewSchemeAdmitsAsIncompatible() throws Exception {
        EvaluationScheme current = persistScheme(4, false, null);
        EvaluationScheme twoExams = persistScheme(2, false, null);
        Classroom classroom = subjectWithSection("pv1", "7001", current);
        persistScore(classroom, GradeItemType.EXAM, 3);

        send(ASSIGNMENTS + "/preview", "DIRECTOR", List.of(classroom.subject().getId()), twoExams.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.blockedCount").value(1))
                .andExpect(jsonPath("$.items[0].status").value("BLOCKED"))
                .andExpect(jsonPath("$.items[0].reason").value("INCOMPATIBLE_GRADES"))
                .andExpect(jsonPath("$.items[0].loadedExamCount").value(3));
        assertThat(storedSchemeOf(classroom.subject())).isEqualTo(current.getId());
    }

    @Test
    void previewMarksSubjectWithCompatibleLoadedGradesAsAssignableAndDoesNotChangeIt() throws Exception {
        EvaluationScheme current = persistScheme(2, false, null);
        EvaluationScheme fourExams = persistScheme(4, false, null);
        Classroom classroom = subjectWithSection("pv2", "7011", current);
        persistScore(classroom, GradeItemType.EXAM, 2);

        send(ASSIGNMENTS + "/preview", "ADMINISTRATIVO", List.of(classroom.subject().getId()), fourExams.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acceptedCount").value(1))
                .andExpect(jsonPath("$.items[0].status").value("ASSIGNABLE"))
                .andExpect(jsonPath("$.items[0].reason").doesNotExist())
                .andExpect(jsonPath("$.items[0].hasLoadedGrades").value(true));
        assertThat(storedSchemeOf(classroom.subject())).isEqualTo(current.getId());
    }

    @Test
    void finalGradeIsIncompatibleWithSchemeWithoutFinal() throws Exception {
        EvaluationScheme withFinal = persistScheme(2, true, null);
        EvaluationScheme withoutFinal = persistScheme(2, false, null);
        Classroom classroom = subjectWithSection("pv3", "7021", withFinal);
        persistScore(classroom, GradeItemType.FINAL, 1);

        send(ASSIGNMENTS + "/preview", "DIRECTOR", List.of(classroom.subject().getId()), withoutFinal.getId())
                .andExpect(jsonPath("$.items[0].reason").value("INCOMPATIBLE_GRADES"))
                .andExpect(jsonPath("$.items[0].finalGradeLoaded").value(true));
    }

    @Test
    void closedCourseBlocksAssignmentEvenWithoutGrades() throws Exception {
        EvaluationScheme current = persistScheme(2, false, null);
        EvaluationScheme other = persistScheme(3, false, null);
        Classroom classroom = subjectWithSection("pv4", "7031", current);
        closeSectionOf(classroom);

        send(ASSIGNMENTS + "/preview", "DIRECTOR", List.of(classroom.subject().getId()), other.getId())
                .andExpect(jsonPath("$.items[0].reason").value("SECTIONS_CLOSED"));
    }

    @Test
    void closedSectionOfPastTermDoesNotBlockAssignmentButClosedSectionOfCurrentTermDoes() throws Exception {
        EvaluationScheme current = persistScheme(2, false, null);
        EvaluationScheme other = persistScheme(3, false, null);
        Classroom pastOnly = subjectWithSection("pv6", "7051", current);
        pastOnly.section().getTerm().setStatus(StatusType.INACTIVE);
        closeSectionOf(pastOnly);
        Classroom pastAndCurrent = subjectWithSection("pv7", "7061", current);
        closeSectionOf(pastAndCurrent);
        SubjectSection pastSection = new SubjectSection();
        pastSection.setName("Comision vieja");
        pastSection.setSubject(pastAndCurrent.subject());
        Term pastTerm = persistTerm(null, null);
        pastTerm.setStatus(StatusType.INACTIVE);
        pastSection.setTerm(pastTerm);
        pastSection.setCapacity(30);
        pastSection.setStatus(StatusType.ACTIVE);
        entityManager.persist(pastSection);
        entityManager.flush();

        send(ASSIGNMENTS + "/preview", "DIRECTOR", List.of(pastOnly.subject().getId(), pastAndCurrent.subject().getId()), other.getId())
                .andExpect(jsonPath("$.items[0].status").value("ASSIGNABLE"))
                .andExpect(jsonPath("$.items[1].reason").value("SECTIONS_CLOSED"));
    }

    @Test
    void unknownAndAlreadyAssignedSubjectsAreReportedWithTheirReason() throws Exception {
        EvaluationScheme current = persistScheme(2, false, null);
        Classroom classroom = subjectWithSection("pv5", "7041", current);

        send(ASSIGNMENTS + "/preview", "DIRECTOR", List.of(classroom.subject().getId(), 999999999L), current.getId())
                .andExpect(jsonPath("$.items[0].reason").value("SCHEME_ALREADY_ASSIGNED"))
                .andExpect(jsonPath("$.items[1].reason").value("SUBJECT_NOT_FOUND"));
    }

    @Test
    void applyAssignsValidSubjectsAndReportsTheBlockedOnesWithoutFailingTheWholeRequest() throws Exception {
        EvaluationScheme current = persistScheme(4, false, null);
        EvaluationScheme twoExams = persistScheme(2, false, null);
        Classroom valid = subjectWithSection("ap1", "7101", current);
        persistScore(valid, GradeItemType.EXAM, 2);
        Classroom incompatible = subjectWithSection("ap2", "7111", current);
        persistScore(incompatible, GradeItemType.EXAM, 3);
        Classroom closed = subjectWithSection("ap3", "7121", current);
        closeSectionOf(closed);

        List<Long> ids = List.of(valid.subject().getId(), incompatible.subject().getId(), closed.subject().getId());
        send(ASSIGNMENTS, "DIRECTOR", ids, twoExams.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acceptedCount").value(1))
                .andExpect(jsonPath("$.blockedCount").value(2))
                .andExpect(jsonPath("$.items[0].status").value("ASSIGNED"))
                .andExpect(jsonPath("$.items[0].previousEvaluationSchemeId").value(current.getId()))
                .andExpect(jsonPath("$.items[1].reason").value("INCOMPATIBLE_GRADES"))
                .andExpect(jsonPath("$.items[2].reason").value("SECTIONS_CLOSED"));

        assertThat(storedSchemeOf(valid.subject())).isEqualTo(twoExams.getId());
        assertThat(storedSchemeOf(incompatible.subject())).isEqualTo(current.getId());
        assertThat(storedSchemeOf(closed.subject())).isEqualTo(current.getId());
    }

    @Test
    void applyKeepsTheLoadedGradesOfTheReassignedSubject() throws Exception {
        EvaluationScheme current = persistScheme(2, false, null);
        EvaluationScheme fourExams = persistScheme(4, false, null);
        Classroom classroom = subjectWithSection("ap4", "7131", current);
        persistScore(classroom, GradeItemType.EXAM, 1);
        persistScore(classroom, GradeItemType.EXAM, 2);

        send(ASSIGNMENTS, "ADMINISTRATIVO", List.of(classroom.subject().getId()), fourExams.getId())
                .andExpect(jsonPath("$.items[0].status").value("ASSIGNED"));

        Long gradedItems = entityManager.createQuery(
                "select count(g) from GradeItem g where g.programSubjectSectionEnrollment.id = :id and g.score is not null",
                Long.class).setParameter("id", classroom.enrollment().getId()).getSingleResult();
        assertThat(gradedItems).isEqualTo(2L);
    }

    @Test
    void applyRecordsWhoChangedWhichSubjectWithPreviousAndNewScheme() throws Exception {
        EvaluationScheme current = persistScheme(2, false, null);
        EvaluationScheme other = persistScheme(3, false, null);
        Classroom classroom = subjectWithSection("ap5", "7141", current);

        send(ASSIGNMENTS, "DIRECTOR", List.of(classroom.subject().getId()), other.getId()).andExpect(status().isOk());

        List<AuditLogEntry> entries = auditLogRepository.findAll().stream()
                .filter(entry -> entry.getAction() == AuditAction.SUBJECT_EVALUATION_SCHEME_CHANGED)
                .filter(entry -> classroom.subject().getId().equals(entry.getEntityId()))
                .toList();
        assertThat(entries).hasSize(1);
        assertThat(entries.get(0).getBeforeValue()).contains(String.valueOf(current.getId()));
        assertThat(entries.get(0).getAfterValue()).contains(String.valueOf(other.getId()));
        assertThat(entries.get(0).getActorPersonId()).isNotNull();
    }

    @Test
    void applyWithUnknownSchemeReturns404() throws Exception {
        EvaluationScheme current = persistScheme(2, false, null);
        Classroom classroom = subjectWithSection("ap6", "7151", current);

        send(ASSIGNMENTS, "DIRECTOR", List.of(classroom.subject().getId()), 999999999L).andExpect(status().isNotFound());
    }

    @Test
    void applyWithEmptySubjectListReturns400() throws Exception {
        EvaluationScheme current = persistScheme(2, false, null);

        send(ASSIGNMENTS, "DIRECTOR", List.of(), current.getId()).andExpect(status().isBadRequest());
    }

    @Test
    void subdirectorTeacherPreceptorAndStudentAreForbidden() throws Exception {
        EvaluationScheme current = persistScheme(2, false, null);
        Classroom classroom = subjectWithSection("ap7", "7161", current);
        List<Long> ids = List.of(classroom.subject().getId());

        for (String role : List.of("SUBDIRECTOR", "DOCENTE", "PRECEPTOR", "ALUMNO")) {
            send(ASSIGNMENTS, role, ids, current.getId()).andExpect(status().isForbidden());
            send(ASSIGNMENTS + "/preview", role, ids, current.getId()).andExpect(status().isForbidden());
        }
    }
}
