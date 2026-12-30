package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.config.TestSubjectCodes;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.evaluation.domain.GradeProjection;
import com.red_escuela.backend.enrollment.exception.SectionEnrollmentNotFoundException;
import com.red_escuela.backend.evaluation.domain.GradeProjection.EvaluationKind;
import com.red_escuela.backend.evaluation.domain.GradeProjection.Goal;
import com.red_escuela.backend.evaluation.domain.GradeProjection.GoalKind;
import org.assertj.core.groups.Tuple;
import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.evaluation.entity.GradeAggregationMethod;
import com.red_escuela.backend.evaluation.entity.GradeItem;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetEntity;
import com.red_escuela.backend.evaluation.entity.SectionGradeItemPublication;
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
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class GradeProjectionCalculatorIT extends AbstractIntegrationTest {

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private GradeProjectionCalculator calculator;
    @Autowired
    private GradingRuleSetMapper mapper;

    private int sequence = 83000000;
    private Institution institution;
    private Program program;
    private Subject subject;
    private Term term;
    private Person actor;

    @BeforeEach
    void persistPlan() {
        institution = new Institution();
        institution.setName("Projection institute");
        entityManager.persist(institution);
        program = new Program();
        program.setName("Projection program");
        program.setTotalYears(3);
        program.setTotalCreditsRequired(100);
        entityManager.persist(program);
        subject = new Subject();
        subject.setCode(TestSubjectCodes.next());
        subject.setName("Projection subject");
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
    void schemeWithFinalGivesTheMinimumToPromoteAndToStayRegular() {
        SubjectSection section = persistSection(scheme(2, 1, true, "4", "6", "7"), null);
        SubjectSectionEnrollment enrollment = persistEnrollment(section, EnrollmentStatus.IN_PROGRESS);
        persistGrade(enrollment, GradeItemType.EXAM, 1, "8");
        publish(section, GradeItemType.EXAM, 1);

        GradeProjection projection = project(enrollment);

        assertThat(projection.state()).isEqualTo(GradeProjection.State.PROJECTED);
        assertThat(projection.hasFinal()).isTrue();
        assertThat(projection.goals()).extracting(Goal::kind).containsExactly(GoalKind.PROMOTION, GoalKind.REGULARITY);
        assertThat(minimumsOf(projection.goals().get(0)))
                .containsExactly(Tuple.tuple(EvaluationKind.EXAM, 2, grade("7")), Tuple.tuple(EvaluationKind.TP, 1, grade("4")));
        assertThat(minimumsOf(projection.goals().get(1)))
                .containsExactly(Tuple.tuple(EvaluationKind.EXAM, 2, grade("4")), Tuple.tuple(EvaluationKind.TP, 1, grade("4")));
    }

    @Test
    void schemeWithoutFinalBalancesTheMinimumsAgainstTheTotalAverage() {
        SubjectSection section = persistSection(scheme(2, 1, false, "4", "7", null), null);
        SubjectSectionEnrollment enrollment = persistEnrollment(section, EnrollmentStatus.IN_PROGRESS);
        persistGrade(enrollment, GradeItemType.EXAM, 1, "8");
        publish(section, GradeItemType.EXAM, 1);

        GradeProjection projection = project(enrollment);

        assertThat(projection.hasFinal()).isFalse();
        assertThat(projection.goals()).extracting(Goal::kind).containsExactly(GoalKind.APPROVAL);
        assertThat(minimumsOf(projection.goals().get(0)))
                .containsExactly(Tuple.tuple(EvaluationKind.EXAM, 2, grade("7")), Tuple.tuple(EvaluationKind.TP, 1, grade("6")));
    }

    @Test
    void gradeBelowThePromotionMinimumLeavesPromotionUnreachableAndNamesIt() {
        SubjectSection section = persistSection(scheme(2, 0, true, "4", "6", "7"), null);
        SubjectSectionEnrollment enrollment = persistEnrollment(section, EnrollmentStatus.IN_PROGRESS);
        persistGrade(enrollment, GradeItemType.EXAM, 1, "5");
        publish(section, GradeItemType.EXAM, 1);

        GradeProjection projection = project(enrollment);

        Goal promotion = projection.goals().get(0);
        assertThat(promotion.reachable()).isFalse();
        assertThat(promotion.blockedBy()).extracting(evaluation -> evaluation.sequence()).containsExactly(1);
        assertThat(projection.goals().get(1).reachable()).isTrue();
    }

    @Test
    void gradeBelowTheRegularMinimumLeavesTheCourseworkUnreachable() {
        SubjectSection section = persistSection(scheme(2, 0, true, "4", "6", "7"), null);
        SubjectSectionEnrollment enrollment = persistEnrollment(section, EnrollmentStatus.IN_PROGRESS);
        persistGrade(enrollment, GradeItemType.EXAM, 1, "3");
        publish(section, GradeItemType.EXAM, 1);

        GradeProjection projection = project(enrollment);

        assertThat(projection.goals()).extracting(Goal::reachable).containsExactly(false, false);
    }

    @Test
    void assignedRuleSetOfTheCommissionDrivesTheMinimums() {
        GradingRuleSetEntity ruleSet = persistRuleSet(List.of(
                new GradingRule("Strict", List.of(
                        new RuleCondition(Connector.AND, RuleInstance.exam(1), ComparisonOperator.GREATER_OR_EQUAL, grade("9")),
                        new RuleCondition(Connector.AND, RuleInstance.exam(2), ComparisonOperator.GREATER_OR_EQUAL, grade("9"))),
                        RuleOutcome.PROMOTES, List.of(RuleInstance.exam(1), RuleInstance.exam(2))),
                new GradingRule("Otherwise", List.of(), RuleOutcome.GOES_TO_FINAL, List.of())));
        SubjectSection section = persistSection(scheme(2, 0, true, "4", "6", "7"), ruleSet.getId());
        SubjectSectionEnrollment enrollment = persistEnrollment(section, EnrollmentStatus.IN_PROGRESS);
        persistGrade(enrollment, GradeItemType.EXAM, 1, "9");
        publish(section, GradeItemType.EXAM, 1);

        GradeProjection projection = project(enrollment);

        assertThat(minimumsOf(projection.goals().get(0))).containsExactly(Tuple.tuple(EvaluationKind.EXAM, 2, grade("9")));
        assertThat(minimumsOf(projection.goals().get(1))).containsExactly(Tuple.tuple(EvaluationKind.EXAM, 2, grade("1")));
    }

    @Test
    void ruleSetThatMixesDirectionsIsNotProjected() {
        GradingRuleSetEntity ruleSet = persistRuleSet(List.of(
                new GradingRule("Mixed", List.of(
                        new RuleCondition(Connector.AND, RuleInstance.exam(1), ComparisonOperator.GREATER_OR_EQUAL, grade("7")),
                        new RuleCondition(Connector.AND, RuleInstance.exam(2), ComparisonOperator.LESS, grade("4"))),
                        RuleOutcome.FAILED, List.of()),
                new GradingRule("Otherwise", List.of(), RuleOutcome.GOES_TO_FINAL, List.of())));
        SubjectSection section = persistSection(scheme(2, 0, true, "4", "6", "7"), ruleSet.getId());
        SubjectSectionEnrollment enrollment = persistEnrollment(section, EnrollmentStatus.IN_PROGRESS);
        persistGrade(enrollment, GradeItemType.EXAM, 1, "8");
        publish(section, GradeItemType.EXAM, 1);

        assertThat(project(enrollment).state()).isEqualTo(GradeProjection.State.NO_DATA);
    }

    @Test
    void unpublishedGradesAreNotUsed() {
        SubjectSection section = persistSection(scheme(2, 0, true, "4", "6", "7"), null);
        SubjectSectionEnrollment enrollment = persistEnrollment(section, EnrollmentStatus.IN_PROGRESS);
        persistGrade(enrollment, GradeItemType.EXAM, 1, "8");

        assertThat(project(enrollment).state()).isEqualTo(GradeProjection.State.NO_DATA);
    }

    @Test
    void weightedAverageWithoutRuleSetIsNotProjected() {
        EvaluationScheme scheme = scheme(2, 0, false, "4", "7", null);
        scheme.setAggregationMethod(GradeAggregationMethod.WEIGHTED_AVERAGE);
        SubjectSection section = persistSection(scheme, null);
        SubjectSectionEnrollment enrollment = persistEnrollment(section, EnrollmentStatus.IN_PROGRESS);
        persistGrade(enrollment, GradeItemType.EXAM, 1, "8");
        publish(section, GradeItemType.EXAM, 1);

        assertThat(project(enrollment).state()).isEqualTo(GradeProjection.State.NO_DATA);
    }

    @Test
    void finishedCourseworkIsNotApplicable() {
        SubjectSection section = persistSection(scheme(2, 0, true, "4", "6", "7"), null);
        SubjectSectionEnrollment enrollment = persistEnrollment(section, EnrollmentStatus.REGULAR);

        assertThat(project(enrollment).state()).isEqualTo(GradeProjection.State.NOT_APPLICABLE);
    }

    @Test
    void anotherStudentCannotReadTheProjection() {
        SubjectSection section = persistSection(scheme(2, 0, true, "4", "6", "7"), null);
        SubjectSectionEnrollment enrollment = persistEnrollment(section, EnrollmentStatus.IN_PROGRESS);
        Long stranger = persistStudent().getId();
        entityManager.flush();

        assertThatThrownBy(() -> calculator.calculateProgramEnrollment(stranger, enrollment.getId()))
                .isInstanceOf(SectionEnrollmentNotFoundException.class);
    }

    private static List<Tuple> minimumsOf(Goal goal) {
        return goal.requirements().stream()
                .map(requirement -> Tuple.tuple(
                        requirement.evaluation().kind(), requirement.evaluation().sequence(), requirement.minimumScore()))
                .toList();
    }

    private GradeProjection project(SubjectSectionEnrollment enrollment) {
        entityManager.flush();
        entityManager.clear();
        return calculator.calculateProgramEnrollment(enrollment.getStudent().getId(), enrollment.getId());
    }

    private GradingRuleSetEntity persistRuleSet(List<GradingRule> rules) {
        LocalDateTime now = LocalDateTime.now();
        GradingRuleSetEntity ruleSet = GradingRuleSetEntity.createDraft(
                "Rules " + TestSubjectCodes.next(), mapper.toRuleEntities(new GradingRuleSet(rules)), actor.getId(), now);
        ruleSet.publishDraft(actor.getId(), now, null);
        entityManager.persist(ruleSet);
        return ruleSet;
    }

    private EvaluationScheme scheme(int exams, int coursework, boolean hasFinal, String minRegular, String minApproval, String promotion) {
        EvaluationScheme scheme = new EvaluationScheme();
        scheme.setName("Scheme " + TestSubjectCodes.next());
        scheme.setExamCountExpected(exams);
        scheme.setTpCountExpected(coursework);
        scheme.setHasFinal(hasFinal);
        scheme.setAggregationMethod(GradeAggregationMethod.SIMPLE_AVERAGE);
        scheme.setMinRegularGrade(grade(minRegular));
        scheme.setMinApprovalGrade(grade(minApproval));
        scheme.setPromotionMinGrade(promotion == null ? null : grade(promotion));
        return scheme;
    }

    private SubjectSection persistSection(EvaluationScheme scheme, Long ruleSetId) {
        entityManager.persist(scheme);
        SubjectSection section = new SubjectSection();
        section.setName("Projection section");
        section.setSubject(subject);
        section.setTerm(term);
        section.setMaxAbsenceRate(Percentage.ofPoints(BigDecimal.valueOf(25)));
        section.setStatus(StatusType.ACTIVE);
        section.setEvaluationSchemeId(scheme.getId());
        section.setGradingRuleSetId(ruleSetId);
        entityManager.persist(section);
        return section;
    }

    private void publish(SubjectSection section, GradeItemType type, int sequenceNumber) {
        entityManager.persist(SectionGradeItemPublication.of(
                SectionKind.PROGRAM, section.getId(), type, sequenceNumber, LocalDateTime.now(), null));
    }

    private SubjectSectionEnrollment persistEnrollment(SubjectSection section, EnrollmentStatus status) {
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
        enrollment.setStatus(status);
        enrollment.setEnrolledAt(LocalDateTime.now());
        enrollment.setAttemptNumber(1);
        entityManager.persist(enrollment);
        return enrollment;
    }

    private void persistGrade(SubjectSectionEnrollment enrollment, GradeItemType type, int sequenceNumber, String score) {
        GradeItem item = new GradeItem();
        item.setProgramSubjectSectionEnrollment(enrollment);
        item.setType(type);
        item.setSequenceNumber(sequenceNumber);
        item.setDate(LocalDateTime.now());
        item.setScore(grade(score));
        entityManager.persist(item);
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
