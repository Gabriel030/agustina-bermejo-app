package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.DocumentType;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.StudentDocument;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.evaluation.domain.ClosureSnapshotResult;
import com.red_escuela.backend.evaluation.entity.ClosureFinalCondition;
import com.red_escuela.backend.evaluation.entity.ClosureStatus;
import com.red_escuela.backend.evaluation.entity.CommissionClosure;
import com.red_escuela.backend.evaluation.entity.CommissionClosureStudent;
import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.evaluation.entity.GradeAggregationMethod;
import com.red_escuela.backend.evaluation.entity.GradeItem;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.evaluation.entity.SectionGradeItemPublication;
import com.red_escuela.backend.evaluation.repository.CommissionClosureStudentRepository;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.testsupport.ApprovedSectionConfigFixture;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ClosureCourseworkBoundariesIT extends AbstractIntegrationTest {

    private static final BigDecimal REGULAR = new BigDecimal("4");

    @Autowired
    private EntityManager entityManager;

    private Program program;

    @Autowired
    private CommissionClosureSnapshotRecorder snapshotRecorder;

    @Autowired
    private CommissionClosureStudentRepository closureStudentRepository;

    @ParameterizedTest(name = "[{index}] hasFinal={0} approval={1} promotion={2} exams={3},{4} tp={5} -> {6}")
    @CsvSource(textBlock = """
            false, 7, 7, 5, 6, 5, FAILED
            false, 7, 7, 6, 8, 7, PROMOTES
            false, 7, 7, 7, 7, 6, FAILED
            false, 7, 7, 7, 7, 7, PROMOTES
            false, 7, 7, 10, 10, 3, FAILED
            false, 7, 7, 4, 4, 4, FAILED
            false, 7, , 5, 6, 5, FAILED
            false, 7, , 6, 8, 7, PROMOTES
            false, 4, , 4, 4, 4, PROMOTES
            false, 4, , 4, 4, 3, FAILED
            false, 4, , 3, 5, 4, PROMOTES
            false, 4, , 3, 4, 4, FAILED
            false, 4, , 4, 4, , PROMOTES
            false, 4, , 3, 4, , FAILED
            true, 6, 7, 7, 7, , PROMOTES
            true, 6, 7, 6, 7, , GOES_TO_FINAL
            true, 6, 7, 4, 4, , GOES_TO_FINAL
            true, 6, 7, 3, 4, , FAILED
            true, 6, 7, 6, 6, , GOES_TO_FINAL
            true, 6, , 8, 9, , GOES_TO_FINAL
            true, 6, , 3, 4, , FAILED
            true, 6, 7, 4, 4, 3, FAILED
            true, 6, 7, 7, 7, 4, PROMOTES
            """, ignoreLeadingAndTrailingWhitespace = true)
    void closureSnapshotAlwaysDecidesTheConditionAtTheBoundaries(
            boolean hasFinal, int approval, Integer promotion, int firstExam, int secondExam, Integer coursework,
            ClosureFinalCondition expected) {
        SubjectSection section = persistSection(persistScheme(hasFinal, approval, promotion, coursework != null));
        SubjectSectionEnrollment enrollment = persistEnrollment(section);
        persistGrade(enrollment, GradeItemType.EXAM, 1, firstExam);
        persistGrade(enrollment, GradeItemType.EXAM, 2, secondExam);
        publish(section, GradeItemType.EXAM, 1);
        publish(section, GradeItemType.EXAM, 2);
        if (coursework != null) {
            persistGrade(enrollment, GradeItemType.TP, 1, coursework);
            publish(section, GradeItemType.TP, 1);
        }
        CommissionClosure closure = CommissionClosure.builder()
                .sectionKind(SectionKind.PROGRAM).sectionId(section.getId()).status(ClosureStatus.DRAFT_AVAILABLE).build();
        entityManager.persist(closure);
        entityManager.flush();

        ClosureSnapshotResult result = snapshotRecorder.recordSnapshot(closure.getId());
        entityManager.flush();
        entityManager.clear();

        assertThat(result.pendingEnrollmentIds()).isEmpty();
        assertThat(closureStudentRepository.findByClosureId(closure.getId())).singleElement()
                .extracting(CommissionClosureStudent::getFinalCondition).isEqualTo(expected);
    }

    private EvaluationScheme persistScheme(boolean hasFinal, int approval, Integer promotion, boolean withCoursework) {
        EvaluationScheme scheme = new EvaluationScheme();
        scheme.setName("Scheme " + System.nanoTime());
        scheme.setExamCountExpected(2);
        scheme.setTpCountExpected(withCoursework ? 1 : 0);
        scheme.setHasFinal(hasFinal);
        scheme.setAggregationMethod(GradeAggregationMethod.SIMPLE_AVERAGE);
        scheme.setMinRegularGrade(Grade.of(REGULAR));
        scheme.setMinApprovalGrade(Grade.of(BigDecimal.valueOf(approval)));
        scheme.setPromotionMinGrade(promotion == null ? null : Grade.of(BigDecimal.valueOf(promotion)));
        entityManager.persist(scheme);
        return scheme;
    }

    private SubjectSection persistSection(EvaluationScheme scheme) {
        CycleTestFixtures fixtures = new CycleTestFixtures(entityManager);
        Term term = fixtures.term(2040 + (int) (System.nanoTime() % 50));
        program = fixtures.program();
        var cycle = fixtures.programCycle(program, term, AcademicOfferingCycleStatus.APPROVED);
        SubjectSection section = fixtures.section(fixtures.subject(), term, StatusType.ACTIVE, cycle);
        section.setMaxAbsenceRate(Percentage.ofPoints(BigDecimal.valueOf(25)));
        section.setEvaluationSchemeId(scheme.getId());
        ApprovedSectionConfigFixture.persistWhenSchemeExpectsCoursework(entityManager, section);
        entityManager.flush();
        return section;
    }

    private SubjectSectionEnrollment persistEnrollment(SubjectSection section) {
        CycleTestFixtures fixtures = new CycleTestFixtures(entityManager);
        Institution institution = new Institution();
        institution.setName("Instituto de prueba");
        entityManager.persist(institution);
        Student student = new Student();
        student.setPerson(fixtures.person());
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        entityManager.persist(student);
        for (DocumentType type : DocumentType.values()) {
            StudentDocument document = new StudentDocument();
            document.setStudent(student);
            document.setType(type);
            document.setFilePath("documents/" + student.getId() + "/" + type);
            document.setUploadedAt(LocalDateTime.now());
            entityManager.persist(document);
        }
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
        return enrollment;
    }

    private void persistGrade(SubjectSectionEnrollment enrollment, GradeItemType type, int sequenceNumber, int score) {
        GradeItem item = new GradeItem();
        item.setProgramSubjectSectionEnrollment(enrollment);
        item.setType(type);
        item.setSequenceNumber(sequenceNumber);
        item.setWeight(0.5);
        item.setDate(LocalDateTime.now());
        item.setScore(Grade.of(BigDecimal.valueOf(score)));
        entityManager.persist(item);
    }

    private void publish(SubjectSection section, GradeItemType type, int sequenceNumber) {
        entityManager.persist(SectionGradeItemPublication.of(
                SectionKind.PROGRAM, section.getId(), type, sequenceNumber, LocalDateTime.now(), null));
    }
}
