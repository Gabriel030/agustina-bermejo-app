package com.red_escuela.backend.simulation;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.ElectiveGroup;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectCategory;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectEquivalence;
import com.red_escuela.backend.enrollment.entity.SubjectEquivalenceStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.graduation.entity.GraduationRequest;
import com.red_escuela.backend.graduation.entity.GraduationRequestStatus;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class GraduationPendingSubjectsInvariantIT extends AbstractIntegrationTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 1);

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private CycleTestFixtures fixtures;
    private Program program;
    private Term term;
    private AcademicOfferingCycle cycle;
    private ProgramEnrollment enrollment;

    @BeforeEach
    void seed() {
        fixtures = new CycleTestFixtures(entityManager);
        Institution institution = new Institution();
        institution.setName("Instituto de prueba");
        entityManager.persist(institution);
        program = fixtures.program();
        term = fixtures.term(2026);
        cycle = fixtures.programCycle(program, term, AcademicOfferingCycleStatus.APPROVED);
        Student student = new Student();
        student.setPerson(fixtures.person());
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        entityManager.persist(student);
        enrollment = new ProgramEnrollment();
        enrollment.setStudent(student);
        enrollment.setProgram(program);
        enrollment.setStatus(ProgramEnrollmentStatus.ENROLLED);
        enrollment.setEnrollmentDate(LocalDateTime.now());
        entityManager.persist(enrollment);
    }

    @Test
    void graduationRequestWithSubjectsApprovedByCourseworkAndEquivalenceIsNotAViolation() {
        Subject byCoursework = curriculumSubject(null);
        Subject byEquivalence = curriculumSubject(null);
        courseworkEnrollment(byCoursework, EnrollmentStatus.APPROVED);
        equivalence(byEquivalence, SubjectEquivalenceStatus.ACTIVE);
        graduationRequest();

        assertThat(violations()).isEmpty();
    }

    @Test
    void graduationRequestWithAMandatorySubjectWithoutApprovalIsAViolation() {
        Subject approved = curriculumSubject(null);
        Subject pending = curriculumSubject(null);
        courseworkEnrollment(approved, EnrollmentStatus.APPROVED);
        courseworkEnrollment(pending, EnrollmentStatus.FAILED);
        graduationRequest();

        assertThat(violations()).hasSize(1);
        assertThat(violations().get(0).detail()).contains(pending.getName());
    }

    @Test
    void voidedEquivalenceDoesNotCountAsApproval() {
        Subject voided = curriculumSubject(null);
        equivalence(voided, SubjectEquivalenceStatus.VOIDED);
        graduationRequest();

        assertThat(violations()).hasSize(1);
    }

    @Test
    void pendingSubjectOfAnElectiveGroupTypedAsMandatoryIsNotAViolation() {
        ElectiveGroup group = new ElectiveGroup();
        group.setName("Grupo " + UUID.randomUUID());
        entityManager.persist(group);
        Subject grouped = curriculumSubject(group);
        courseworkEnrollment(grouped, EnrollmentStatus.FAILED);
        graduationRequest();

        assertThat(violations()).isEmpty();
    }

    @Test
    void pendingSubjectTypedAsElectiveWithoutGroupIsAViolation() {
        Subject orphanElective = curriculumSubject(null, ProgramSubjectCategory.ELECTIVE);
        courseworkEnrollment(orphanElective, EnrollmentStatus.FAILED);
        graduationRequest();

        assertThat(violations()).hasSize(1);
        assertThat(violations().get(0).detail()).contains(orphanElective.getName());
    }

    private List<InvariantViolation> violations() {
        entityManager.flush();
        InvariantChecker checker = new InvariantChecker(new NamedParameterJdbcTemplate(jdbcTemplate));
        return checker.detect(AcademicInvariants.GRADUATION_WITH_PENDING_SUBJECTS, DAY).stream()
                .filter(violation -> violation.detail().contains("graduation_request"))
                .toList();
    }

    private Subject curriculumSubject(ElectiveGroup group) {
        return curriculumSubject(group, ProgramSubjectCategory.MANDATORY);
    }

    private Subject curriculumSubject(ElectiveGroup group, ProgramSubjectCategory category) {
        Subject subject = fixtures.subject();
        ProgramSubject entry = new ProgramSubject();
        entry.setProgram(program);
        entry.setPlan(enrollment.getPlan());
        entry.setSubject(subject);
        entry.setCredits(4);
        entry.setCurricularYear(1);
        entry.setStatus(StatusType.ACTIVE);
        entry.setElectiveGroup(group);
        entry.setCategory(category);
        entityManager.persist(entry);
        return subject;
    }

    private void courseworkEnrollment(Subject subject, EnrollmentStatus status) {
        SubjectSection section = fixtures.section(subject, term, StatusType.ACTIVE, cycle);
        SubjectSectionEnrollment created = new SubjectSectionEnrollment();
        created.setStudent(enrollment.getStudent());
        created.setProgramEnrollment(enrollment);
        created.setSubjectSection(section);
        created.setStatus(status);
        created.setEnrolledAt(LocalDateTime.now());
        created.setAttemptNumber(1);
        entityManager.persist(created);
    }

    private void equivalence(Subject subject, SubjectEquivalenceStatus status) {
        Long actorId = fixtures.person().getId();
        boolean voided = status == SubjectEquivalenceStatus.VOIDED;
        entityManager.persist(SubjectEquivalence.builder().programEnrollment(enrollment)
                .subjectId(subject.getId()).originInstitution("Universidad de origen")
                .originSubjectName("Materia de origen").recognizedOn(LocalDate.of(2026, 3, 1))
                .resolutionNumber("RES-" + UUID.randomUUID()).reason("Estudios previos")
                .status(status).recordedById(actorId).recordedAt(LocalDateTime.now())
                .voidedById(voided ? actorId : null).voidedAt(voided ? LocalDateTime.now() : null)
                .voidReason(voided ? "Anulada" : null).build());
    }

    private void graduationRequest() {
        GraduationRequest request = new GraduationRequest();
        request.setProgramEnrollment(enrollment);
        request.setStatus(GraduationRequestStatus.REQUESTED);
        request.setRequestedAt(LocalDateTime.now());
        entityManager.persist(request);
    }
}
