package com.red_escuela.backend.academicstructure.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.dto.AssignGradingRuleSetRequest;
import com.red_escuela.backend.academicstructure.dto.AssignGradingRuleSetToSubjectsRequest;
import com.red_escuela.backend.academicstructure.entity.CourseSubject;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.characterization.coursework.CourseworkCharacterizationSupport;
import com.red_escuela.backend.evaluation.entity.ClosureStatus;
import com.red_escuela.backend.evaluation.entity.CommissionClosure;
import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetEntity;
import com.red_escuela.backend.evaluation.rules.ComparisonOperator;
import com.red_escuela.backend.evaluation.rules.Connector;
import com.red_escuela.backend.evaluation.rules.GradingRule;
import com.red_escuela.backend.evaluation.rules.GradingRuleSet;
import com.red_escuela.backend.evaluation.rules.RuleCondition;
import com.red_escuela.backend.evaluation.rules.RuleInstance;
import com.red_escuela.backend.evaluation.rules.RuleOutcome;
import com.red_escuela.backend.evaluation.specialist.GradingRuleSetMapper;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditLogRepository;
import com.red_escuela.backend.shared.domain.Grade;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

class GradingRuleSetAssignmentIT extends CourseworkCharacterizationSupport {

    private static final String SUBJECT_ASSIGNMENTS = "/subjects/grading-rule-set-assignments";

    @Autowired
    private GradingRuleSetMapper mapper;
    @Autowired
    private AuditLogRepository auditLogRepository;

    private Person director() {
        return persistPerson("director." + System.nanoTime(), String.valueOf(System.nanoTime()), "DIRECTOR");
    }

    private static Grade grade(String value) {
        return Grade.of(new BigDecimal(value));
    }

    private List<GradingRule> rulesUsingExams(int highestExam) {
        List<RuleCondition> conditions = java.util.stream.IntStream.rangeClosed(1, highestExam)
                .mapToObj(number -> new RuleCondition(
                        Connector.AND, RuleInstance.exam(number), ComparisonOperator.LESS, grade("4")))
                .toList();
        return List.of(
                new GradingRule("Parcial desaprobado", conditions, RuleOutcome.FAILED, List.of()),
                new GradingRule("Regular, va a final", List.of(), RuleOutcome.GOES_TO_FINAL, List.of()));
    }

    private GradingRuleSetEntity persistRuleSet(String name, List<GradingRule> rules, boolean published) {
        Person author = persistPerson("author." + System.nanoTime(), String.valueOf(System.nanoTime()), "DIRECTOR");
        LocalDateTime now = LocalDateTime.now();
        GradingRuleSetEntity ruleSet = GradingRuleSetEntity.createDraft(
                name, mapper.toRuleEntities(new GradingRuleSet(rules)), author.getId(), now);
        if (published) {
            ruleSet.publishDraft(author.getId(), now, null);
        }
        entityManager.persist(ruleSet);
        entityManager.flush();
        return ruleSet;
    }

    private Classroom subjectWithSection(String key, String dni, EvaluationScheme scheme) {
        Classroom classroom = persistClassroom(key, dni, null, null, 10, 10,
                com.red_escuela.backend.academicstructure.domain.InstructorRole.LEAD);
        classroom.subject().setEvaluationSchemeId(scheme.getId());
        entityManager.flush();
        return classroom;
    }

    private ResultActions assignToSubjects(Person caller, String path, List<Long> subjectIds, Long ruleSetId) throws Exception {
        return postJson(caller, path, new AssignGradingRuleSetToSubjectsRequest(subjectIds, ruleSetId));
    }

    private Long storedRuleSetOf(Subject subject) {
        entityManager.flush();
        entityManager.refresh(subject);
        return subject.getGradingRuleSetId();
    }

    @Test
    void givenPublishedRuleSet_whenPreviewing_thenSubjectIsAssignableAndNothingChanges() throws Exception {
        EvaluationScheme scheme = persistScheme(2, true, 7.0);
        Classroom classroom = subjectWithSection("gp1", "8001", scheme);
        GradingRuleSetEntity ruleSet = persistRuleSet("Estricto", rulesUsingExams(2), true);

        assignToSubjects(director(), SUBJECT_ASSIGNMENTS + "/preview", List.of(classroom.subject().getId()), ruleSet.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acceptedCount").value(1))
                .andExpect(jsonPath("$.items[0].status").value("ASSIGNABLE"));

        assertThat(storedRuleSetOf(classroom.subject())).isNull();
    }

    @Test
    void givenPublishedRuleSet_whenAssigning_thenSubjectKeepsItAndTheChangeIsAudited() throws Exception {
        EvaluationScheme scheme = persistScheme(2, true, 7.0);
        Classroom classroom = subjectWithSection("gp2", "8011", scheme);
        GradingRuleSetEntity ruleSet = persistRuleSet("Estricto", rulesUsingExams(2), true);

        assignToSubjects(director(), SUBJECT_ASSIGNMENTS, List.of(classroom.subject().getId()), ruleSet.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].status").value("ASSIGNED"))
                .andExpect(jsonPath("$.items[0].previousGradingRuleSetId").doesNotExist());

        assertThat(storedRuleSetOf(classroom.subject())).isEqualTo(ruleSet.getId());
        entityManager.flush();
        assertThat(auditLogRepository.findAll()).anySatisfy(entry -> {
            assertThat(entry.getAction()).isEqualTo(AuditAction.GRADING_RULE_SET_ASSIGNMENT_CHANGED);
            assertThat(entry.getEntityType()).isEqualTo(AuditEntityType.SUBJECT);
            assertThat(entry.getEntityId()).isEqualTo(classroom.subject().getId());
        });
    }

    @Test
    void givenRuleSetWithoutPublishedVersion_whenAssigning_thenIsRejectedWithConflict() throws Exception {
        EvaluationScheme scheme = persistScheme(2, true, 7.0);
        Classroom classroom = subjectWithSection("gp3", "8021", scheme);
        GradingRuleSetEntity draftOnly = persistRuleSet("Borrador", rulesUsingExams(2), false);

        assignToSubjects(director(), SUBJECT_ASSIGNMENTS, List.of(classroom.subject().getId()), draftOnly.getId())
                .andExpect(status().isConflict());

        assertThat(storedRuleSetOf(classroom.subject())).isNull();
    }

    @Test
    void givenRetiredRuleSet_whenAssigningToANewSubject_thenIsRejectedWithConflict() throws Exception {
        EvaluationScheme scheme = persistScheme(2, true, 7.0);
        Classroom classroom = subjectWithSection("gp4", "8031", scheme);
        GradingRuleSetEntity retired = persistRuleSet("De baja", rulesUsingExams(2), true);
        retired.retire(retired.getCreatedById(), LocalDateTime.now());
        entityManager.flush();

        assignToSubjects(director(), SUBJECT_ASSIGNMENTS, List.of(classroom.subject().getId()), retired.getId())
                .andExpect(status().isConflict());
    }

    @Test
    void givenRuleSetAlreadyAssigned_whenAssigningAgain_thenSubjectIsBlocked() throws Exception {
        EvaluationScheme scheme = persistScheme(2, true, 7.0);
        Classroom classroom = subjectWithSection("gp5", "8041", scheme);
        GradingRuleSetEntity ruleSet = persistRuleSet("Estricto", rulesUsingExams(2), true);
        classroom.subject().setGradingRuleSetId(ruleSet.getId());
        entityManager.flush();

        assignToSubjects(director(), SUBJECT_ASSIGNMENTS, List.of(classroom.subject().getId(), 999999999L), ruleSet.getId())
                .andExpect(jsonPath("$.items[0].reason").value("RULE_SET_ALREADY_ASSIGNED"))
                .andExpect(jsonPath("$.items[1].reason").value("SUBJECT_NOT_FOUND"));
    }

    @Test
    void givenSubjectWithRuleSet_whenAssigningNull_thenGoesBackToTheSystemTemplate() throws Exception {
        EvaluationScheme scheme = persistScheme(2, true, 7.0);
        Classroom classroom = subjectWithSection("gp6", "8051", scheme);
        GradingRuleSetEntity ruleSet = persistRuleSet("Estricto", rulesUsingExams(2), true);
        classroom.subject().setGradingRuleSetId(ruleSet.getId());
        entityManager.flush();

        assignToSubjects(director(), SUBJECT_ASSIGNMENTS, List.of(classroom.subject().getId()), null)
                .andExpect(jsonPath("$.items[0].status").value("ASSIGNED"))
                .andExpect(jsonPath("$.items[0].previousGradingRuleSetId").value(ruleSet.getId()));

        assertThat(storedRuleSetOf(classroom.subject())).isNull();
    }

    @Test
    void givenRuleSetUsingMoreExamsThanTheScheme_whenAssigning_thenSubjectIsBlockedAsIncompatible() throws Exception {
        EvaluationScheme twoExams = persistScheme(2, true, 7.0);
        Classroom classroom = subjectWithSection("gp7", "8061", twoExams);
        GradingRuleSetEntity needsThreeExams = persistRuleSet("Tres parciales", rulesUsingExams(3), true);

        assignToSubjects(director(), SUBJECT_ASSIGNMENTS, List.of(classroom.subject().getId()), needsThreeExams.getId())
                .andExpect(jsonPath("$.items[0].reason").value("INCOMPATIBLE_SCHEME_SHAPE"));

        assertThat(storedRuleSetOf(classroom.subject())).isNull();
    }

    @Test
    void givenTeacher_whenAssigning_thenIsForbidden() throws Exception {
        EvaluationScheme scheme = persistScheme(2, true, 7.0);
        Classroom classroom = subjectWithSection("gp8", "8071", scheme);
        GradingRuleSetEntity ruleSet = persistRuleSet("Estricto", rulesUsingExams(2), true);

        assignToSubjects(classroom.teacher(), SUBJECT_ASSIGNMENTS, List.of(classroom.subject().getId()), ruleSet.getId())
                .andExpect(status().isForbidden());
    }

    @Test
    void givenRuleSetOnTheSubjectAndAnExceptionOnTheSection_whenReadingTheEffectiveRuleSet_thenSourceFollowsTheMostSpecific() throws Exception {
        EvaluationScheme scheme = persistScheme(2, true, 7.0);
        Classroom classroom = subjectWithSection("gp9", "8081", scheme);
        GradingRuleSetEntity subjectLevel = persistRuleSet("De la materia", rulesUsingExams(2), true);
        GradingRuleSetEntity sectionLevel = persistRuleSet("De la comisión", rulesUsingExams(1), true);
        String path = "/program-sections/" + classroom.section().getId() + "/grading-rule-set";
        Person caller = director();

        getAs(caller, path)
                .andExpect(jsonPath("$.source").value("SYSTEM_TEMPLATE"))
                .andExpect(jsonPath("$.gradingRuleSetId").doesNotExist());
        classroom.subject().setGradingRuleSetId(subjectLevel.getId());
        entityManager.flush();
        getAs(caller, path)
                .andExpect(jsonPath("$.source").value("SUBJECT"))
                .andExpect(jsonPath("$.gradingRuleSetName").value("De la materia"))
                .andExpect(jsonPath("$.versionNumber").value(1));
        putJson(caller, path, new AssignGradingRuleSetRequest(sectionLevel.getId())).andExpect(status().isOk());
        getAs(caller, path)
                .andExpect(jsonPath("$.source").value("SECTION"))
                .andExpect(jsonPath("$.gradingRuleSetName").value("De la comisión"));
    }

    @Test
    void givenRetiredRuleSetAlreadyAssigned_whenReadingTheEffectiveRuleSet_thenItKeepsWorking() throws Exception {
        EvaluationScheme scheme = persistScheme(2, true, 7.0);
        Classroom classroom = subjectWithSection("gp10", "8091", scheme);
        GradingRuleSetEntity ruleSet = persistRuleSet("Vigente hasta hoy", rulesUsingExams(2), true);
        classroom.subject().setGradingRuleSetId(ruleSet.getId());
        ruleSet.retire(ruleSet.getCreatedById(), LocalDateTime.now());
        entityManager.flush();

        getAs(director(), "/program-sections/" + classroom.section().getId() + "/grading-rule-set")
                .andExpect(jsonPath("$.source").value("SUBJECT"))
                .andExpect(jsonPath("$.versionNumber").value(1));
    }

    @Test
    void givenSectionWithConfirmedClosure_whenSettingAnException_thenIsRejectedWithConflict() throws Exception {
        EvaluationScheme scheme = persistScheme(2, true, 7.0);
        Classroom classroom = subjectWithSection("gp11", "8101", scheme);
        GradingRuleSetEntity ruleSet = persistRuleSet("Estricto", rulesUsingExams(2), true);
        CommissionClosure closure = CommissionClosure.builder().sectionKind(SectionKind.PROGRAM)
                .sectionId(classroom.section().getId()).status(ClosureStatus.DRAFT_AVAILABLE).lockVersion(0L).build();
        closure.closeAutomatically(LocalDateTime.now(), "ACTA-" + classroom.section().getId());
        entityManager.persist(closure);
        entityManager.flush();

        putJson(director(), "/program-sections/" + classroom.section().getId() + "/grading-rule-set",
                new AssignGradingRuleSetRequest(ruleSet.getId())).andExpect(status().isConflict());
    }

    @Test
    void givenCourseSubject_whenAssigningARuleSet_thenItsSectionsInheritIt() throws Exception {
        EvaluationScheme scheme = persistScheme(2, true, 7.0);
        CourseClassroom course = courseClassroom("gp12", "8111", scheme);
        CourseSubject courseSubject = course.section().getCourseSubject();
        GradingRuleSetEntity ruleSet = persistRuleSet("Estricto", rulesUsingExams(2), true);
        Person caller = director();

        putJson(caller, "/course-subjects/" + courseSubject.getId() + "/grading-rule-set", new AssignGradingRuleSetRequest(ruleSet.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gradingRuleSetId").value(ruleSet.getId()));

        getAs(caller, "/course-sections/" + course.section().getId() + "/grading-rule-set")
                .andExpect(jsonPath("$.source").value("SUBJECT"))
                .andExpect(jsonPath("$.gradingRuleSetName").value("Estricto"));
    }
}
