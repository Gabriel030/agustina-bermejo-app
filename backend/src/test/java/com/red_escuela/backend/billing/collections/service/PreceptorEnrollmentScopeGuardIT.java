package com.red_escuela.backend.billing.collections.service;

import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.billing.collections.domain.EnrollmentKind;
import com.red_escuela.backend.billing.collections.exception.EnrollmentPaymentStandingNotFoundException;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.CourseSubjectSectionEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.identity.coverage.PreceptorCoverageFixtures;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.repository.PreceptorAssignmentRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.testsupport.AcademicReproductionFixtures;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Tag("D-563")
class PreceptorEnrollmentScopeGuardIT extends AbstractIntegrationTest {

    @Autowired private EntityManager entityManager;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PreceptorAssignmentRepository assignments;
    @Autowired private PreceptorEnrollmentScopeGuard guard;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private PermissionSnapshotCache permissionSnapshotCache;

    private PreceptorCoverageFixtures coverageFixtures;
    private AcademicReproductionFixtures academicFixtures;
    private Person preceptor;
    private Program program;
    private Student student;

    @BeforeEach
    void seed() {
        coverageFixtures = new PreceptorCoverageFixtures(entityManager, roleRepository, assignments);
        academicFixtures = new AcademicReproductionFixtures(entityManager);
        preceptor = coverageFixtures.person("PRECEPTOR");
        program = academicFixtures.program("Carrera alcance " + System.nanoTime());
        student = academicFixtures.student("9" + System.nanoTime() % 10000000);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
        permissionSnapshotCache.invalidate();
    }

    private void authenticateAs(Long personId, String... roles) {
        String[] authorities = java.util.Arrays.stream(roles).map(role -> "ROLE_" + role).toArray(String[]::new);
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(String.valueOf(personId), null, authorities));
    }

    private ProgramEnrollment programEnrollmentInCohort(ProgramCohort cohort) {
        ProgramEnrollment enrollment = academicFixtures.programEnrollment(student, program, ProgramEnrollmentStatus.ENROLLED);
        enrollment.setProgramCohort(cohort);
        entityManager.flush();
        return enrollment;
    }

    private CourseEnrollment courseEnrollmentInSection(CourseSubjectSection section) {
        Course course = section.getCourseSubject().getCourse();
        CourseEnrollment enrollment = new CourseEnrollment();
        enrollment.setStudent(student);
        enrollment.setCourse(course);
        enrollment.setStatus(EnrollmentStatus.ENROLLED);
        enrollment.setEnrollmentDate(LocalDateTime.now());
        entityManager.persist(enrollment);
        CourseSubjectSectionEnrollment sectionEnrollment = new CourseSubjectSectionEnrollment();
        sectionEnrollment.setStudent(student);
        sectionEnrollment.setCourseEnrollment(enrollment);
        sectionEnrollment.setCourseSubjectSection(section);
        sectionEnrollment.setStatus(EnrollmentStatus.ENROLLED);
        sectionEnrollment.setEnrolledAt(LocalDateTime.now());
        entityManager.persist(sectionEnrollment);
        entityManager.flush();
        return enrollment;
    }

    @Test
    void preceptorSeesTheProgramEnrollmentOfAnAssignedCohort() {
        ProgramCohort cohort = coverageFixtures.cohort();
        coverageFixtures.assignToCohort(preceptor, cohort);
        ProgramEnrollment enrollment = programEnrollmentInCohort(cohort);
        authenticateAs(preceptor.getId(), "PRECEPTOR");

        assertThatCode(() -> guard.requireEnrollmentInScopeOfCurrentUser(EnrollmentKind.PROGRAM, enrollment.getId())).doesNotThrowAnyException();
    }

    @Test
    void preceptorSeesTheProgramEnrollmentOfAnAssignedSubjectSection() {
        SubjectSection section = coverageFixtures.subjectSection();
        coverageFixtures.assignToSubjectSection(preceptor, section);
        ProgramEnrollment enrollment = academicFixtures.programEnrollment(student, program, ProgramEnrollmentStatus.ENROLLED);
        academicFixtures.sectionEnrollment(student, enrollment, section, EnrollmentStatus.IN_PROGRESS);
        entityManager.flush();
        authenticateAs(preceptor.getId(), "PRECEPTOR");

        assertThatCode(() -> guard.requireEnrollmentInScopeOfCurrentUser(EnrollmentKind.PROGRAM, enrollment.getId())).doesNotThrowAnyException();
    }

    @Test
    void preceptorDoesNotSeeTheProgramEnrollmentOfAnotherCohort() {
        coverageFixtures.assignToCohort(preceptor, coverageFixtures.cohort());
        PreceptorCoverageFixtures otherFixtures = new PreceptorCoverageFixtures(entityManager, roleRepository, assignments);
        ProgramEnrollment enrollment = programEnrollmentInCohort(otherFixtures.cohort());
        authenticateAs(preceptor.getId(), "PRECEPTOR");

        assertThatThrownBy(() -> guard.requireEnrollmentInScopeOfCurrentUser(EnrollmentKind.PROGRAM, enrollment.getId()))
                .isInstanceOf(EnrollmentPaymentStandingNotFoundException.class);
    }

    @Test
    void preceptorWithoutAssignmentsDoesNotSeeAnyProgramEnrollment() {
        ProgramEnrollment enrollment = programEnrollmentInCohort(coverageFixtures.cohort());
        authenticateAs(preceptor.getId(), "PRECEPTOR");

        assertThatThrownBy(() -> guard.requireEnrollmentInScopeOfCurrentUser(EnrollmentKind.PROGRAM, enrollment.getId()))
                .isInstanceOf(EnrollmentPaymentStandingNotFoundException.class);
    }

    @Test
    void preceptorDoesNotSeeTheProgramEnrollmentWhoseSectionEnrollmentIsWithdrawn() {
        SubjectSection section = coverageFixtures.subjectSection();
        coverageFixtures.assignToSubjectSection(preceptor, section);
        ProgramEnrollment enrollment = academicFixtures.programEnrollment(student, program, ProgramEnrollmentStatus.ENROLLED);
        academicFixtures.sectionEnrollment(student, enrollment, section, EnrollmentStatus.WITHDRAWN);
        entityManager.flush();
        authenticateAs(preceptor.getId(), "PRECEPTOR");

        assertThatThrownBy(() -> guard.requireEnrollmentInScopeOfCurrentUser(EnrollmentKind.PROGRAM, enrollment.getId()))
                .isInstanceOf(EnrollmentPaymentStandingNotFoundException.class);
    }

    @Test
    void preceptorSeesTheCourseEnrollmentOfAnAssignedCourseSection() {
        CourseSubjectSection section = coverageFixtures.courseSection();
        coverageFixtures.assignToCourseSection(preceptor, section);
        CourseEnrollment enrollment = courseEnrollmentInSection(section);
        authenticateAs(preceptor.getId(), "PRECEPTOR");

        assertThatCode(() -> guard.requireEnrollmentInScopeOfCurrentUser(EnrollmentKind.COURSE, enrollment.getId())).doesNotThrowAnyException();
    }

    @Test
    void preceptorDoesNotSeeTheCourseEnrollmentOfAnotherCourseSection() {
        coverageFixtures.assignToCourseSection(preceptor, coverageFixtures.courseSection());
        CourseEnrollment enrollment = courseEnrollmentInSection(coverageFixtures.courseSection());
        authenticateAs(preceptor.getId(), "PRECEPTOR");

        assertThatThrownBy(() -> guard.requireEnrollmentInScopeOfCurrentUser(EnrollmentKind.COURSE, enrollment.getId()))
                .isInstanceOf(EnrollmentPaymentStandingNotFoundException.class);
    }

    @Test
    void administrativeSeesAnyEnrollmentWithoutAssignments() {
        ProgramEnrollment enrollment = programEnrollmentInCohort(coverageFixtures.cohort());
        Person administrative = coverageFixtures.person("ADMINISTRATIVO");
        authenticateAs(administrative.getId(), "ADMINISTRATIVO");

        assertThatCode(() -> guard.requireEnrollmentInScopeOfCurrentUser(EnrollmentKind.PROGRAM, enrollment.getId())).doesNotThrowAnyException();
    }

    @Test
    void directorSeesAnyEnrollmentWithoutAssignments() {
        CourseEnrollment enrollment = courseEnrollmentInSection(coverageFixtures.courseSection());
        Person director = coverageFixtures.person("DIRECTOR");
        authenticateAs(director.getId(), "DIRECTOR");

        assertThatCode(() -> guard.requireEnrollmentInScopeOfCurrentUser(EnrollmentKind.COURSE, enrollment.getId())).doesNotThrowAnyException();
    }

    @Test
    void preceptorWhoIsAlsoAdministrativeSeesAnyEnrollment() {
        ProgramEnrollment enrollment = programEnrollmentInCohort(coverageFixtures.cohort());
        authenticateAs(preceptor.getId(), "PRECEPTOR", "ADMINISTRATIVO");

        assertThatCode(() -> guard.requireEnrollmentInScopeOfCurrentUser(EnrollmentKind.PROGRAM, enrollment.getId())).doesNotThrowAnyException();
    }

    @Test
    void roleWithoutReadAllPaymentStandingSeesTheEnrollmentOfItsLinksWhateverItsName() {
        ProgramCohort assigned = coverageFixtures.cohort();
        coverageFixtures.assignToCohort(preceptor, assigned);
        ProgramEnrollment enrollment = programEnrollmentInCohort(assigned);
        authenticateAs(preceptor.getId(), "AUDITOR_WITHOUT_ALL");

        assertThatCode(() -> guard.requireEnrollmentInScopeOfCurrentUser(EnrollmentKind.PROGRAM, enrollment.getId())).doesNotThrowAnyException();
    }

    @Test
    void roleWithoutReadAllPaymentStandingGetsNotFoundOutsideItsLinksWhateverItsName() {
        coverageFixtures.assignToCohort(preceptor, coverageFixtures.cohort());
        PreceptorCoverageFixtures otherFixtures = new PreceptorCoverageFixtures(entityManager, roleRepository, assignments);
        ProgramEnrollment enrollment = programEnrollmentInCohort(otherFixtures.cohort());
        authenticateAs(preceptor.getId(), "AUDITOR_WITHOUT_ALL");

        assertThatThrownBy(() -> guard.requireEnrollmentInScopeOfCurrentUser(EnrollmentKind.PROGRAM, enrollment.getId()))
                .isInstanceOf(EnrollmentPaymentStandingNotFoundException.class);
    }

    @Test
    void administrativeWithoutReadAllPaymentStandingIsLimitedToItsLinks() {
        ProgramEnrollment enrollment = programEnrollmentInCohort(coverageFixtures.cohort());
        Person administrative = coverageFixtures.person("ADMINISTRATIVO");
        jdbcTemplate.update("delete from role_permission where role = ? and permission_id in (select id from permission where code = ?)",
                "ADMINISTRATIVO", "billing.read_payment_standing_all");
        permissionSnapshotCache.invalidate();
        authenticateAs(administrative.getId(), "ADMINISTRATIVO");

        assertThatThrownBy(() -> guard.requireEnrollmentInScopeOfCurrentUser(EnrollmentKind.PROGRAM, enrollment.getId()))
                .isInstanceOf(EnrollmentPaymentStandingNotFoundException.class);
    }}
