package com.red_escuela.backend.graduation.controller;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.graduation.repository.GraduationRequestRepository;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.testsupport.TestCurriculumPlans;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class GraduationRequestNotEligibleIT extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private TransactionTemplate transactions;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private GraduationRequestRepository graduationRequestRepository;

    private Long enrollmentId;
    private Long studentId;
    private Long subjectId;
    private String studentToken;

    @BeforeEach
    void seedEnrollmentWithAPendingMandatorySubject() {
        transactions.executeWithoutResult(status -> {
            CycleTestFixtures fixtures = new CycleTestFixtures(entityManager);
            Institution institution = new Institution();
            institution.setName("Instituto de prueba");
            entityManager.persist(institution);
            Program program = fixtures.program();
            Subject subject = fixtures.subject();
            ProgramSubject entry = new ProgramSubject();
            entry.setProgram(program);
            entry.setPlan(TestCurriculumPlans.planOf(program));
            entry.setSubject(subject);
            entry.setCredits(4);
            entry.setCurricularYear(1);
            entry.setStatus(StatusType.ACTIVE);
            entityManager.persist(entry);
            Person person = fixtures.person();
            Role role = roleRepository.findByName("ALUMNO").orElseThrow();
            person.getRoles().add(role);
            Student student = new Student();
            student.setPerson(person);
            student.setInstitution(institution);
            student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
            entityManager.persist(student);
            ProgramEnrollment enrollment = new ProgramEnrollment();
            enrollment.setStudent(student);
            enrollment.setProgram(program);
            enrollment.setStatus(ProgramEnrollmentStatus.ENROLLED);
            enrollment.setEnrollmentDate(LocalDateTime.now());
            entityManager.persist(enrollment);
            entityManager.flush();
            enrollmentId = enrollment.getId();
            studentId = student.getId();
            subjectId = subject.getId();
            studentToken = jwtService.generateAccessToken(person);
        });
    }

    @AfterEach
    void deleteCreatedGraduationRequests() {
        transactions.executeWithoutResult(status ->
                entityManager.createQuery("delete from GraduationRequest").executeUpdate());
    }

    @Test
    void requestingGraduationWithPendingMandatorySubjectsReturnsBadRequestAndCreatesNothing() throws Exception {
        mockMvc.perform(post("/me/program-enrollments/" + enrollmentId + "/graduation-request")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("NOT_ELIGIBLE_FOR_GRADUATION"));

        assertThat(graduationRequestRepository.findAll()).isEmpty();
    }

    @Test
    void requestingGraduationAfterApprovingThePendingMandatorySubjectCreatesTheRequest() throws Exception {
        approvePendingSubject();

        mockMvc.perform(post("/me/program-enrollments/" + enrollmentId + "/graduation-request")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().is2xxSuccessful());

        assertThat(graduationRequestRepository.findAll()).hasSize(1);
    }

    private void approvePendingSubject() {
        transactions.executeWithoutResult(status -> {
            Term term = new CycleTestFixtures(entityManager).term(2026);
            SubjectSection section = new SubjectSection();
            section.setName("Comision de prueba");
            section.setSubject(entityManager.getReference(Subject.class, subjectId));
            section.setTerm(term);
            section.setStatus(StatusType.ACTIVE);
            entityManager.persist(section);
            SubjectSectionEnrollment passed = new SubjectSectionEnrollment();
            passed.setStudent(entityManager.getReference(Student.class, studentId));
            passed.setProgramEnrollment(entityManager.getReference(ProgramEnrollment.class, enrollmentId));
            passed.setSubjectSection(section);
            passed.setStatus(EnrollmentStatus.APPROVED);
            passed.setEnrolledAt(LocalDateTime.now());
            passed.setAttemptNumber(1);
            entityManager.persist(passed);
        });
    }
}
