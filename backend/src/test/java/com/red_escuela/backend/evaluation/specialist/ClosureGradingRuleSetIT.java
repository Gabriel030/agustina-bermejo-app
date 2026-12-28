package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.config.TestSubjectCodes;
import com.red_escuela.backend.enrollment.entity.DocumentType;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.StudentDocument;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.evaluation.domain.AppliedGradingRule;
import com.red_escuela.backend.evaluation.domain.ClosureStudentAssessment;
import com.red_escuela.backend.evaluation.entity.ClosureFinalCondition;
import com.red_escuela.backend.evaluation.entity.ClosureStatus;
import com.red_escuela.backend.evaluation.entity.CommissionClosure;
import com.red_escuela.backend.evaluation.entity.CommissionClosureStudent;
import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.evaluation.entity.GradeAggregationMethod;
import com.red_escuela.backend.evaluation.entity.GradeItem;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetEntity;
import com.red_escuela.backend.evaluation.entity.SectionGradeItemPublication;
import com.red_escuela.backend.evaluation.repository.CommissionClosureStudentRepository;
import com.red_escuela.backend.evaluation.rules.ComparisonOperator;
import com.red_escuela.backend.evaluation.rules.Connector;
import com.red_escuela.backend.evaluation.rules.GradingRule;
import com.red_escuela.backend.evaluation.rules.GradingRuleSet;
import com.red_escuela.backend.evaluation.rules.RuleCondition;
import com.red_escuela.backend.evaluation.rules.RuleInstance;
import com.red_escuela.backend.evaluation.rules.RuleOutcome;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.testsupport.TermFixtures;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ClosureGradingRuleSetIT extends AbstractIntegrationTest {

    private static final String STRICT_PROMOTION = "Promociona solo con nueve";
    private static final String OTHERWISE_TO_FINAL = "Va a final en cualquier otro caso";

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private ClosureRequirementsCalculator calculator;
    @Autowired
    private CommissionClosureSnapshotRecorder snapshotRecorder;
    @Autowired
    private CommissionClosureStudentRepository closureStudentRepository;
    @Autowired
    private SectionGradingRuleSetResolver resolver;
    @Autowired
    private GradingRuleSetMapper mapper;

    private int sequence = 82000000;
    private Institution institution;
    private Program program;
    private Subject subject;
    private Term term;
    private Person actor;

    @BeforeEach
    void persistPlan() {
        institution = new Institution();
        institution.setName("Rules institute");
        entityManager.persist(institution);
        program = new Program();
        program.setName("Rules program");
        program.setTotalYears(3);
        program.setTotalCreditsRequired(100);
        entityManager.persist(program);
        subject = new Subject();
        subject.setCode(TestSubjectCodes.next());
        subject.setName("Rules subject");
        entityManager.persist(subject);
        ProgramSubject entry = new ProgramSubject();
        entry.setProgram(program);
        entry.setPlan(com.red_escuela.backend.testsupport.TestCurriculumPlans.planOf(program));
        entry.setSubject(subject);
        entry.setCredits(4);
        entry.setStatus(StatusType.ACTIVE);
        entityManager.persist(entry);
        term = TermFixtures.newTerm();
        term.setYear(2026);
        term.setDescription("2026-1C");
        term.setStatus(StatusType.ACTIVE);
        entityManager.persist(term);
        actor = persistPerson();
    }

    @Test
    void givenNoAssignedRuleSet_whenCalculating_thenSystemTemplateDecidesAndRecordsItsRuleWithoutVersion() {
        SubjectSection section = persistSection(null);
        persistStudentWithExams(section, 8, 9);

        ClosureStudentAssessment assessment = calculate(section).get(0);

        assertThat(assessment.finalCondition()).contains(ClosureFinalCondition.PROMOTES);
        assertThat(assessment.appliedRule()).contains(new AppliedGradingRule(null, 1, "Promociona con todos los parciales"));
    }

    @Test
    void givenSystemTemplate_whenStudentFailsAnExam_thenFailedAndRecordsTheFailureRule() {
        SubjectSection section = persistSection(null);
        persistStudentWithExams(section, 2, 9);

        ClosureStudentAssessment assessment = calculate(section).get(0);

        assertThat(assessment.finalCondition()).contains(ClosureFinalCondition.FAILED);
        assertThat(assessment.appliedRule().orElseThrow().name()).isEqualTo("Parcial desaprobado");
    }

    @Test
    void givenStricterAssignedRuleSet_whenStudentWouldPromoteWithTemplate_thenGoesToFinalWithTheAssignedRule() {
        GradingRuleSetEntity ruleSet = persistPublishedStrictRuleSet();
        SubjectSection section = persistSection(ruleSet.getId());
        persistStudentWithExams(section, 8, 9);

        ClosureStudentAssessment assessment = calculate(section).get(0);

        assertThat(assessment.finalCondition()).contains(ClosureFinalCondition.GOES_TO_FINAL);
        AppliedGradingRule applied = assessment.appliedRule().orElseThrow();
        assertThat(applied.name()).isEqualTo(OTHERWISE_TO_FINAL);
        assertThat(applied.position()).isEqualTo(2);
        assertThat(applied.ruleSetVersionId()).isEqualTo(ruleSet.latestPublishedVersion().orElseThrow().getId());
    }

    @Test
    void givenAssignedRuleSet_whenStudentMeetsItsPromotionRule_thenPromotesWithTheFinalGradeOfThatRule() {
        GradingRuleSetEntity ruleSet = persistPublishedStrictRuleSet();
        SubjectSection section = persistSection(ruleSet.getId());
        persistStudentWithExams(section, 9, 10);

        ClosureStudentAssessment assessment = calculate(section).get(0);

        assertThat(assessment.finalCondition()).contains(ClosureFinalCondition.PROMOTES);
        assertThat(assessment.promotionGrade()).isEqualTo(Grade.of(new BigDecimal("9.50")));
        assertThat(assessment.appliedRule().orElseThrow().name()).isEqualTo(STRICT_PROMOTION);
    }

    @Test
    void givenAssignedRuleSetThatPromotes_whenDocumentsAreIncomplete_thenPromotionIsConditional() {
        GradingRuleSetEntity ruleSet = persistPublishedStrictRuleSet();
        SubjectSection section = persistSection(ruleSet.getId());
        persistStudentWithExams(section, 9, 10, false);

        ClosureStudentAssessment assessment = calculate(section).get(0);

        assertThat(assessment.finalCondition()).contains(ClosureFinalCondition.PROMOTION_CONDITIONAL);
        assertThat(assessment.appliedRule().orElseThrow().name()).isEqualTo(STRICT_PROMOTION);
    }

    @Test
    void givenRuleSetAssignedToTheSubject_whenSectionHasNoException_thenSectionInheritsIt() {
        GradingRuleSetEntity ruleSet = persistPublishedStrictRuleSet();
        subject.setGradingRuleSetId(ruleSet.getId());
        SubjectSection section = persistSection(null);
        persistStudentWithExams(section, 8, 9);

        ClosureStudentAssessment assessment = calculate(section).get(0);

        assertThat(assessment.finalCondition()).contains(ClosureFinalCondition.GOES_TO_FINAL);
    }

    @Test
    void givenRuleSetOnTheSubjectAndExceptionOnTheSection_whenCalculating_thenTheSectionExceptionWins() {
        GradingRuleSetEntity strict = persistPublishedStrictRuleSet();
        GradingRuleSetEntity lenient = persistPublishedRuleSet("Todos promocionan", List.of(
                new GradingRule("Promociona siempre", List.of(), RuleOutcome.PROMOTES,
                        List.of(RuleInstance.exam(1), RuleInstance.exam(2)))));
        subject.setGradingRuleSetId(strict.getId());
        SubjectSection section = persistSection(lenient.getId());
        persistStudentWithExams(section, 5, 5);

        ClosureStudentAssessment assessment = calculate(section).get(0);

        assertThat(assessment.finalCondition()).contains(ClosureFinalCondition.PROMOTES);
        assertThat(section.effectiveGradingRuleSetId()).isEqualTo(lenient.getId());
    }

    @Test
    void givenRuleSetWithAFutureVersion_whenResolvingForTermsBeforeAndAfterIt_thenEachGetsItsVersion() {
        GradingRuleSetEntity ruleSet = persistPublishedStrictRuleSet();
        Term nextTerm = persistTermStartingOn(LocalDateTime.of(2999, 3, 1, 0, 0));
        ruleSet.replaceDraft(ruleSet.getName(), mapper.toRuleEntities(new GradingRuleSet(strictRules())), actor.getId(), LocalDateTime.now());
        ruleSet.publishDraft(actor.getId(), LocalDateTime.now(), nextTerm.getId());
        entityManager.flush();

        int beforeVersion = resolver.findApplicableVersion(ruleSet.getId(), LocalDate.of(2999, 2, 28)).orElseThrow().getNumber();
        int onStartVersion = resolver.findApplicableVersion(ruleSet.getId(), LocalDate.of(2999, 3, 1)).orElseThrow().getNumber();
        int afterVersion = resolver.findApplicableVersion(ruleSet.getId(), LocalDate.of(2999, 6, 1)).orElseThrow().getNumber();

        assertThat(beforeVersion).isEqualTo(1);
        assertThat(onStartVersion).isEqualTo(2);
        assertThat(afterVersion).isEqualTo(2);
    }

    @Test
    void givenAssignedRuleSet_whenRecordingTheSnapshot_thenRowKeepsVersionAndAppliedRule() {
        GradingRuleSetEntity ruleSet = persistPublishedStrictRuleSet();
        SubjectSection section = persistSection(ruleSet.getId());
        persistStudentWithExams(section, 8, 9);
        CommissionClosure closure = CommissionClosure.builder()
                .sectionKind(SectionKind.PROGRAM).sectionId(section.getId()).status(ClosureStatus.DRAFT_AVAILABLE).build();
        entityManager.persist(closure);
        entityManager.flush();

        snapshotRecorder.recordSnapshot(closure.getId());
        entityManager.flush();
        entityManager.clear();

        CommissionClosureStudent row = closureStudentRepository.findByClosureId(closure.getId()).get(0);
        assertThat(row.getGradingRuleSetVersionId()).isEqualTo(ruleSet.latestPublishedVersion().orElseThrow().getId());
        assertThat(row.getAppliedRulePosition()).isEqualTo(2);
        assertThat(row.getAppliedRuleName()).isEqualTo(OTHERWISE_TO_FINAL);
    }

    @Test
    void givenSystemTemplate_whenRecordingTheSnapshot_thenRowHasNoVersionButKeepsTheAppliedRule() {
        SubjectSection section = persistSection(null);
        persistStudentWithExams(section, 8, 9);
        CommissionClosure closure = CommissionClosure.builder()
                .sectionKind(SectionKind.PROGRAM).sectionId(section.getId()).status(ClosureStatus.DRAFT_AVAILABLE).build();
        entityManager.persist(closure);
        entityManager.flush();

        snapshotRecorder.recordSnapshot(closure.getId());
        entityManager.flush();
        entityManager.clear();

        CommissionClosureStudent row = closureStudentRepository.findByClosureId(closure.getId()).get(0);
        assertThat(row.getGradingRuleSetVersionId()).isNull();
        assertThat(row.getAppliedRulePosition()).isEqualTo(1);
        assertThat(row.getAppliedRuleName()).isEqualTo("Promociona con todos los parciales");
    }

    private List<ClosureStudentAssessment> calculate(SubjectSection section) {
        entityManager.flush();
        entityManager.clear();
        return calculator.calculate(SectionKind.PROGRAM, section.getId());
    }

    private List<GradingRule> strictRules() {
        List<RuleCondition> bothAtLeastNine = List.of(
                new RuleCondition(Connector.AND, RuleInstance.exam(1), ComparisonOperator.GREATER_OR_EQUAL, grade("9")),
                new RuleCondition(Connector.AND, RuleInstance.exam(2), ComparisonOperator.GREATER_OR_EQUAL, grade("9")));
        return List.of(
                new GradingRule(STRICT_PROMOTION, bothAtLeastNine, RuleOutcome.PROMOTES,
                        List.of(RuleInstance.exam(1), RuleInstance.exam(2))),
                new GradingRule(OTHERWISE_TO_FINAL, List.of(), RuleOutcome.GOES_TO_FINAL, List.of()));
    }

    private GradingRuleSetEntity persistPublishedStrictRuleSet() {
        return persistPublishedRuleSet("Estricto", strictRules());
    }

    private GradingRuleSetEntity persistPublishedRuleSet(String name, List<GradingRule> rules) {
        LocalDateTime now = LocalDateTime.now();
        GradingRuleSetEntity ruleSet = GradingRuleSetEntity.createDraft(
                name, mapper.toRuleEntities(new GradingRuleSet(rules)), actor.getId(), now);
        ruleSet.publishDraft(actor.getId(), now, null);
        entityManager.persist(ruleSet);
        entityManager.flush();
        return ruleSet;
    }

    private Term persistTermStartingOn(LocalDateTime start) {
        Term nextTerm = TermFixtures.newTerm();
        nextTerm.setYear(2999);
        nextTerm.setDescription("2999-1C");
        nextTerm.setStatus(StatusType.ACTIVE);
        nextTerm.setStartDate(start);
        entityManager.persist(nextTerm);
        return nextTerm;
    }

    private SubjectSection persistSection(Long sectionRuleSetId) {
        EvaluationScheme scheme = new EvaluationScheme();
        scheme.setName("Scheme " + TestSubjectCodes.next());
        scheme.setExamCountExpected(2);
        scheme.setTpCountExpected(0);
        scheme.setHasFinal(true);
        scheme.setAggregationMethod(GradeAggregationMethod.SIMPLE_AVERAGE);
        scheme.setMinRegularGrade(grade("4"));
        scheme.setMinApprovalGrade(grade("6"));
        scheme.setPromotionMinGrade(grade("7"));
        entityManager.persist(scheme);
        SubjectSection section = new SubjectSection();
        section.setName("Rules section");
        section.setSubject(subject);
        section.setTerm(term);
        section.setMaxAbsenceRate(Percentage.ofPoints(BigDecimal.valueOf(25)));
        section.setStatus(StatusType.ACTIVE);
        section.setEvaluationSchemeId(scheme.getId());
        section.setGradingRuleSetId(sectionRuleSetId);
        entityManager.persist(section);
        entityManager.persist(SectionGradeItemPublication.of(
                SectionKind.PROGRAM, section.getId(), GradeItemType.EXAM, 1, LocalDateTime.now(), null));
        entityManager.persist(SectionGradeItemPublication.of(
                SectionKind.PROGRAM, section.getId(), GradeItemType.EXAM, 2, LocalDateTime.now(), null));
        return section;
    }

    private void persistStudentWithExams(SubjectSection section, int firstExam, int secondExam) {
        persistStudentWithExams(section, firstExam, secondExam, true);
    }

    private void persistStudentWithExams(SubjectSection section, int firstExam, int secondExam, boolean documentsComplete) {
        Student student = persistStudent();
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
        enrollment.setAttemptNumber(1);
        entityManager.persist(enrollment);
        persistExam(enrollment, 1, firstExam);
        persistExam(enrollment, 2, secondExam);
        if (documentsComplete) {
            for (DocumentType type : DocumentType.values()) {
                persistDocument(student, type);
            }
        }
    }

    private void persistExam(SubjectSectionEnrollment enrollment, int sequenceNumber, int score) {
        GradeItem item = new GradeItem();
        item.setProgramSubjectSectionEnrollment(enrollment);
        item.setType(GradeItemType.EXAM);
        item.setSequenceNumber(sequenceNumber);
        item.setWeight(0.5);
        item.setDate(LocalDateTime.now());
        item.setScore(Grade.of(BigDecimal.valueOf(score)));
        entityManager.persist(item);
    }

    private void persistDocument(Student student, DocumentType type) {
        StudentDocument document = new StudentDocument();
        document.setStudent(student);
        document.setType(type);
        document.setFilePath("documents/" + student.getId() + "/" + type);
        document.setUploadedAt(LocalDateTime.now());
        entityManager.persist(document);
    }

    private Person persistPerson() {
        String dni = String.valueOf(sequence++);
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName("Name" + dni);
        person.setLastname("Last" + dni);
        person.setDni(dni);
        person.setUsername(dni);
        person.setEmail(dni + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        entityManager.persist(person);
        return person;
    }

    private Student persistStudent() {
        Student student = new Student();
        student.setPerson(persistPerson());
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        entityManager.persist(student);
        return student;
    }

    private static Grade grade(String value) {
        return Grade.of(new BigDecimal(value));
    }
}
