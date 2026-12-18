package com.red_escuela.backend.enrollment.controller;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlanIntermediateTitle;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanIntermediateTitleRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectRepository;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.SubjectEquivalence;
import com.red_escuela.backend.enrollment.entity.SubjectEquivalenceStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.enrollment.service.ProgramEnrollmentRaceFixtures;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.testsupport.TermFixtures;
import com.red_escuela.backend.testsupport.TestCurriculumPlans;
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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class IntermediateTitleEligibilityControllerTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private ProgramSubjectRepository programSubjectRepository;
    @Autowired
    private CurriculumPlanIntermediateTitleRepository titleRepository;

    private ProgramEnrollmentRaceFixtures fixtures;
    private ProgramEnrollment enrollment;
    private List<ProgramSubject> entries;

    @BeforeEach
    void seed() {
        fixtures = new ProgramEnrollmentRaceFixtures(entityManager);
        CycleTestFixtures cycle = fixtures.cycle();
        Program program = cycle.program();
        cycle.subjectInPlanOf(program);
        cycle.subjectInPlanOf(program);
        cycle.subjectInPlanOf(program);
        entityManager.flush();
        CurriculumPlan plan = TestCurriculumPlans.planOf(program);
        entries = programSubjectRepository.findByPlanIdOrderById(plan.getId());
        titleRepository.save(CurriculumPlanIntermediateTitle.define(plan, "Técnico", LocalDate.of(2026, 1, 1), null, 8, null,
                new LinkedHashSet<>(List.of(entries.get(0).getId(), entries.get(1).getId())), LocalDateTime.now()));
        enrollment = fixtures.programEnrollment(program);
        entityManager.flush();
    }

    private String token(String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setUsername("elig-" + roleName.toLowerCase() + "-" + System.nanoTime());
        person.setEmail(person.getUsername() + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
        entityManager.persist(person);
        entityManager.flush();
        return "Bearer " + jwtService.generateAccessToken(person);
    }

    private String studentToken(ProgramEnrollment owner) {
        Role role = roleRepository.findByName("ALUMNO").orElseThrow();
        owner.getStudent().getPerson().getRoles().add(role);
        entityManager.persist(owner.getStudent().getPerson());
        entityManager.flush();
        return "Bearer " + jwtService.generateAccessToken(owner.getStudent().getPerson());
    }

    private void approveByEquivalence(ProgramSubject entry, LocalDate recognizedOn, SubjectEquivalenceStatus status) {
        Person actor = fixtures.cycle().person();
        boolean voided = status == SubjectEquivalenceStatus.VOIDED;
        entityManager.persist(SubjectEquivalence.builder().programEnrollment(enrollment)
                .subjectId(entry.getSubject().getId()).originInstitution("Universidad de origen")
                .originSubjectName("Materia de origen").originScore(Grade.of(new BigDecimal("8.00")))
                .recognizedOn(recognizedOn).resolutionNumber("RES-1").reason("Estudios previos").status(status)
                .recordedById(actor.getId()).recordedAt(LocalDateTime.now())
                .voidedById(voided ? actor.getId() : null).voidedAt(voided ? LocalDateTime.now() : null)
                .voidReason(voided ? "Cargada por error" : null).build());
        entityManager.flush();
    }

    private void approveByCoursework(ProgramSubject entry, LocalDate finalScoreDate) {
        Subject subject = entry.getSubject();
        Term term = TermFixtures.newTerm();
        term.setYear(2026);
        term.setDescription("2026-1C");
        term.setStatus(StatusType.ACTIVE);
        entityManager.persist(term);
        SubjectSection section = new SubjectSection();
        section.setName(subject.getName() + " - Com A");
        section.setSubject(subject);
        section.setTerm(term);
        section.setCapacity(30);
        section.setStatus(StatusType.ACTIVE);
        entityManager.persist(section);
        SubjectSectionEnrollment sectionEnrollment = new SubjectSectionEnrollment();
        sectionEnrollment.setStudent(enrollment.getStudent());
        sectionEnrollment.setProgramEnrollment(enrollment);
        sectionEnrollment.setSubjectSection(section);
        sectionEnrollment.setStatus(EnrollmentStatus.APPROVED);
        sectionEnrollment.setEnrolledAt(LocalDateTime.now());
        sectionEnrollment.setAttemptNumber(1);
        sectionEnrollment.setFinalScore(Grade.of(new BigDecimal("7.00")));
        sectionEnrollment.setFinalScoreDate(finalScoreDate);
        entityManager.persist(sectionEnrollment);
        entityManager.flush();
    }

    @Test
    void noApprovalsMeansNotEligibleWithEverySubjectAndCreditMissing() throws Exception {
        mockMvc.perform(get("/program-enrollments/{id}/intermediate-titles", enrollment.getId())
                        .header("Authorization", token("ADMINISTRATIVO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titles.length()").value(1))
                .andExpect(jsonPath("$.titles[0].eligible").value(false))
                .andExpect(jsonPath("$.titles[0].missingSubjects.length()").value(2))
                .andExpect(jsonPath("$.titles[0].accumulatedCredits").value(0))
                .andExpect(jsonPath("$.titles[0].missingCredits").value(8));
    }

    @Test
    void subjectApprovedByActiveEquivalenceCountsAndTheOtherOneStaysMissing() throws Exception {
        approveByEquivalence(entries.get(0), LocalDate.of(2026, 4, 1), SubjectEquivalenceStatus.ACTIVE);

        mockMvc.perform(get("/program-enrollments/{id}/intermediate-titles", enrollment.getId())
                        .header("Authorization", token("ADMINISTRATIVO")))
                .andExpect(jsonPath("$.titles[0].eligible").value(false))
                .andExpect(jsonPath("$.titles[0].missingSubjects.length()").value(1))
                .andExpect(jsonPath("$.titles[0].missingSubjects[0].programSubjectId").value(entries.get(1).getId()))
                .andExpect(jsonPath("$.titles[0].accumulatedCredits").value(4))
                .andExpect(jsonPath("$.titles[0].missingCredits").value(4));
    }

    @Test
    void equivalenceAndCourseworkTogetherMakeTheStudentEligibleSinceTheLatterApprovalDate() throws Exception {
        approveByEquivalence(entries.get(0), LocalDate.of(2026, 4, 1), SubjectEquivalenceStatus.ACTIVE);
        approveByCoursework(entries.get(1), LocalDate.of(2026, 7, 15));

        mockMvc.perform(get("/program-enrollments/{id}/intermediate-titles", enrollment.getId())
                        .header("Authorization", token("DIRECTOR")))
                .andExpect(jsonPath("$.titles[0].eligible").value(true))
                .andExpect(jsonPath("$.titles[0].eligibleSince").value("2026-07-15"))
                .andExpect(jsonPath("$.titles[0].missingSubjects.length()").value(0))
                .andExpect(jsonPath("$.titles[0].missingCredits").value(0));
    }

    @Test
    void voidedEquivalenceDoesNotCount() throws Exception {
        approveByEquivalence(entries.get(0), LocalDate.of(2026, 4, 1), SubjectEquivalenceStatus.VOIDED);
        approveByCoursework(entries.get(1), LocalDate.of(2026, 7, 15));

        mockMvc.perform(get("/program-enrollments/{id}/intermediate-titles", enrollment.getId())
                        .header("Authorization", token("ADMINISTRATIVO")))
                .andExpect(jsonPath("$.titles[0].eligible").value(false))
                .andExpect(jsonPath("$.titles[0].missingSubjects[0].programSubjectId").value(entries.get(0).getId()));
    }

    @Test
    void studentSeesOnlyItsOwnEnrollmentAndAnotherStudentGets404() throws Exception {
        approveByCoursework(entries.get(0), LocalDate.of(2026, 5, 2));
        ProgramEnrollment stranger = fixtures.programEnrollment(enrollment.getProgram());
        entityManager.flush();

        mockMvc.perform(get("/me/program-enrollments/{id}/intermediate-titles", enrollment.getId())
                        .header("Authorization", studentToken(enrollment)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titles[0].accumulatedCredits").value(4));
        mockMvc.perform(get("/me/program-enrollments/{id}/intermediate-titles", enrollment.getId())
                        .header("Authorization", studentToken(stranger)))
                .andExpect(status().isNotFound());
    }

    @Test
    void teacherCannotReadEligibilityAndAStudentCannotUseTheStaffRoute() throws Exception {
        mockMvc.perform(get("/program-enrollments/{id}/intermediate-titles", enrollment.getId())
                        .header("Authorization", token("DOCENTE")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/program-enrollments/{id}/intermediate-titles", enrollment.getId())
                        .header("Authorization", studentToken(enrollment)))
                .andExpect(status().isForbidden());
    }

    @Test
    void planWithoutTitlesReturnsAnEmptyList() throws Exception {
        titleRepository.deleteAll();
        entityManager.flush();

        mockMvc.perform(get("/program-enrollments/{id}/intermediate-titles", enrollment.getId())
                        .header("Authorization", token("ADMINISTRATIVO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titles.length()").value(0));
    }
}
