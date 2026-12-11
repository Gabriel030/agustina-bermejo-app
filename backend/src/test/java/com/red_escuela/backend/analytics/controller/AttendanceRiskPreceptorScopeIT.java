package com.red_escuela.backend.analytics.controller;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.attendance.entity.Attendance;
import com.red_escuela.backend.attendance.entity.AttendanceStatus;
import com.red_escuela.backend.billing.entity.ProgramYearBillingTemplate;
import com.red_escuela.backend.billing.planning.TestTemplateTerms;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PreceptorAssignment;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.PreceptorAssignmentRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;

import static com.red_escuela.backend.attendance.entity.AttendanceStatus.ABSENT;
import static com.red_escuela.backend.attendance.entity.AttendanceStatus.PRESENT;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AttendanceRiskPreceptorScopeIT extends AbstractIntegrationTest {

    private static final AtomicInteger SEQUENCE = new AtomicInteger();
    private static final LocalDate FIRST_CLASS = LocalDate.of(2025, 9, 1);
    private static final String LIST_PATH = "/analytics/attendance-risk";
    private static final String COUNT_PATH = "/analytics/attendance-risk/count";

    @Autowired private MockMvc mockMvc;
    @Autowired private EntityManager entityManager;
    @Autowired private RoleRepository roleRepository;
    @Autowired private JwtService jwtService;
    @Autowired private PreceptorAssignmentRepository assignments;

    private CycleTestFixtures fixtures;
    private Institution institution;
    private Instructor recorder;
    private Term term;
    private Program program;
    private ProgramCohort cohort;
    private SubjectSection assignedSection;
    private SubjectSection otherSection;
    private SubjectSectionEnrollment inAssignedSection;
    private SubjectSectionEnrollment inOtherSection;
    private SubjectSectionEnrollment inAssignedCohort;
    private Person director;

    @BeforeEach
    void seedThreeRiskyEnrollmentsInDifferentScopes() {
        fixtures = new CycleTestFixtures(entityManager);
        term = fixtures.term(2040 + (int) (System.nanoTime() % 50));
        program = fixtures.program();
        var cycle = fixtures.programCycle(program, term, AcademicOfferingCycleStatus.APPROVED);
        assignedSection = riskySection(cycle);
        otherSection = riskySection(cycle);
        recorder = fixtures.instructor();
        institution = new Institution();
        institution.setName("Instituto de prueba");
        entityManager.persist(institution);
        director = person("DIRECTOR");
        cohort = persistCohort();
        inAssignedSection = enroll(assignedSection, null);
        inOtherSection = enroll(otherSection, null);
        inAssignedCohort = enroll(otherSection, cohort);
    }

    @Test
    void preceptorAssignedToASectionSeesOnlyThatSectionEnrollments() throws Exception {
        Person preceptor = person("PRECEPTOR");
        assignToSection(preceptor, assignedSection);

        expectVisible(preceptor, inAssignedSection);
    }

    @Test
    void preceptorAssignedToACohortSeesOnlyThatCohortEnrollments() throws Exception {
        Person preceptor = person("PRECEPTOR");
        assignToCohort(preceptor, cohort);

        expectVisible(preceptor, inAssignedCohort);
    }

    @Test
    void preceptorWithSectionAndCohortAssignmentsSeesTheUnion() throws Exception {
        Person preceptor = person("PRECEPTOR");
        assignToSection(preceptor, assignedSection);
        assignToCohort(preceptor, cohort);

        expectVisible(preceptor, inAssignedSection, inAssignedCohort);
    }

    @Test
    void preceptorWithoutAssignmentsGetsAnEmptyListAndZeroCountInsteadOfForbidden() throws Exception {
        Person preceptor = person("PRECEPTOR");

        expectVisible(preceptor);
    }

    @Test
    void directorAndAdministrativeSeeEveryEnrollment() throws Exception {
        expectVisible(director, inAssignedSection, inOtherSection, inAssignedCohort);
        expectVisible(person("ADMINISTRATIVO"), inAssignedSection, inOtherSection, inAssignedCohort);
    }

    private void expectVisible(Person person, SubjectSectionEnrollment... visible) throws Exception {
        String token = "Bearer " + jwtService.generateAccessToken(person);
        var list = mockMvc.perform(get(LIST_PATH).param("programId", program.getId().toString()).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(visible.length))
                .andExpect(jsonPath("$.items.length()").value(visible.length));
        for (int index = 0; index < visible.length; index++) {
            final long expectedId = visible[index].getId();
            list.andExpect(jsonPath("$.items[?(@.enrollmentId == " + expectedId + ")]").exists());
        }
        mockMvc.perform(get(COUNT_PATH).param("programId", program.getId().toString()).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(visible.length));
    }

    private SubjectSection riskySection(com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle cycle) {
        SubjectSection section = fixtures.section(fixtures.subject(), term, StatusType.ACTIVE, cycle);
        section.setMaxAbsenceRate(Percentage.ofPoints(BigDecimal.valueOf(25)));
        return section;
    }

    private ProgramCohort persistCohort() {
        ProgramYearBillingTemplate template = new ProgramYearBillingTemplate();
        template.setProgram(program);
        template.setTerm(term);
        TestTemplateTerms.setRecurringFeeInvoicesCount(template, 10);
        template.setCreatedByPersonId(director.getId());
        entityManager.persist(template);
        TestTemplateTerms.publish(entityManager, template);
        ProgramCohort created = new ProgramCohort();
        created.setTemplateId(template.getId());
        created.setProgramId(program.getId());
        created.setTermId(term.getId());
        created.setIntake(CohortIntake.SECOND);
        created.setAdmissionStart(LocalDate.now().minusDays(30));
        created.setAdmissionEnd(LocalDate.now().plusDays(30));
        created.setCursadaStart(LocalDate.now());
        created.setCreatedBy(director);
        entityManager.persist(created);
        entityManager.flush();
        return created;
    }

    private void assignToSection(Person preceptor, SubjectSection section) {
        assignments.saveAndFlush(PreceptorAssignment.builder().personId(preceptor.getId())
                .subjectSectionId(section.getId()).createdBy(director.getId()).build());
    }

    private void assignToCohort(Person preceptor, ProgramCohort target) {
        assignments.saveAndFlush(PreceptorAssignment.builder().personId(preceptor.getId())
                .programCohortId(target.getId()).createdBy(director.getId()).build());
    }

    private SubjectSectionEnrollment enroll(SubjectSection section, ProgramCohort programCohort) {
        Student student = new Student();
        student.setPerson(fixtures.person());
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        entityManager.persist(student);
        ProgramEnrollment programEnrollment = new ProgramEnrollment();
        programEnrollment.setStudent(student);
        programEnrollment.setProgram(program);
        programEnrollment.setProgramCohort(programCohort);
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
        AttendanceStatus[] statuses = {ABSENT, ABSENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT};
        for (int index = 0; index < statuses.length; index++) {
            Attendance attendance = new Attendance();
            attendance.setProgramSubjectSectionEnrollment(enrollment);
            attendance.setClassDate(FIRST_CLASS.plusDays(index));
            attendance.setStatus(statuses[index]);
            attendance.setRecordedBy(recorder);
            entityManager.persist(attendance);
        }
        entityManager.flush();
        return enrollment;
    }

    private Person person(String roleName) {
        String key = "ars" + System.nanoTime() + SEQUENCE.incrementAndGet();
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName("Persona");
        person.setLastname(key);
        person.setUsername(key);
        person.setEmail(key + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }
}
