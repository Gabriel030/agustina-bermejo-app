package com.red_escuela.backend.academicstructure.controller;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.red_escuela.backend.academicstructure.domain.CurricularTerm;
import com.red_escuela.backend.academicstructure.dto.CreateProgramSubjectRequest;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectCategory;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectStatus;
import com.red_escuela.backend.academicstructure.service.ProgramSubjectService;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.config.TestSubjectCodes;
import com.red_escuela.backend.enrollment.service.ProgramEnrollmentRaceFixtures;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.test.web.servlet.ResultMatcher;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CurriculumPlanControllerTest extends AbstractIntegrationTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private ProgramSubjectService programSubjectService;
    @Autowired
    private CurriculumPlanRepository curriculumPlanRepository;
    @Autowired
    private Clock clock;

    private String administrativeToken() {
        return tokenWithRole("ADMINISTRATIVO");
    }

    private String tokenWithRole(String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setUsername("plan-" + roleName.toLowerCase() + "-" + System.nanoTime());
        person.setEmail(person.getUsername() + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        Role role = roleRepository.findByName(roleName).orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        entityManager.flush();
        return "Bearer " + jwtService.generateAccessToken(person);
    }

    private ProgramSubject entryOf(Program program) {
        Subject subject = new Subject();
        subject.setStatus(SubjectStatus.ACTIVE);
        subject.setCode(TestSubjectCodes.next());
        subject.setName("Materia " + subject.getCode());
        entityManager.persist(subject);
        entityManager.flush();
        return programSubjectService.addSubject(program.getId(), new CreateProgramSubjectRequest(
                subject.getId(), ProgramSubjectCategory.MANDATORY, 1, CurricularTerm.FIRST, 10, null, null, null));
    }

    private Program persistProgram() {
        Program program = new Program();
        program.setName("Tecnicatura HTTP " + System.nanoTime());
        program.setTotalYears(3);
        entityManager.persist(program);
        entityManager.flush();
        return program;
    }

    private long createDraftId(String token, Long programId, String body) throws Exception {
        String response = mockMvc.perform(post("/programs/{id}/curriculum-plans", programId)
                        .contentType(MediaType.APPLICATION_JSON).header("Authorization", token).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(response);
        return json.get("id").asLong();
    }

    @Test
    void editingCreditsOfAPlanWithEnrolledStudentsReturns409WithTheLockedCode() throws Exception {
        String token = administrativeToken();
        Program program = new ProgramEnrollmentRaceFixtures(entityManager).cycle().program();
        ProgramSubject entry = entryOf(program);
        new ProgramEnrollmentRaceFixtures(entityManager).programEnrollment(program);
        entityManager.flush();

        mockMvc.perform(put("/program-subjects/{id}", entry.getId())
                        .contentType(MediaType.APPLICATION_JSON).header("Authorization", token).content("{\"credits\":20}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CURRICULUM_PLAN_LOCKED"));
    }

    @Test
    void activatingAnAlreadyActivePlanReturns409WithTheTransitionCode() throws Exception {
        String token = administrativeToken();
        Program program = persistProgram();
        Long planId = entryOf(program).getPlan().getId();

        mockMvc.perform(post("/curriculum-plans/{id}/activate", planId).header("Authorization", token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_CURRICULUM_PLAN_TRANSITION"));
    }

    @Test
    void activatingADraftWithoutSubjectsReturns409WithTheWithoutSubjectsCode() throws Exception {
        String token = administrativeToken();
        Program program = persistProgram();
        entryOf(program);
        long draftId = createDraftId(token, program.getId(), "{\"name\":\"Vacío\",\"validFrom\":\"2028-03-01\"}");

        mockMvc.perform(post("/curriculum-plans/{id}/activate", draftId).header("Authorization", token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CURRICULUM_PLAN_WITHOUT_SUBJECTS"));
    }

    @Test
    void expiringWithAGraduationDeadlineBeforeTheExpirationReturns400WithTheDatesCode() throws Exception {
        String token = administrativeToken();
        Program program = persistProgram();
        Long planId = entryOf(program).getPlan().getId();

        mockMvc.perform(post("/curriculum-plans/{id}/expire", planId)
                        .contentType(MediaType.APPLICATION_JSON).header("Authorization", token)
                        .content("{\"expiresOn\":\"2030-12-31\",\"graduationDeadline\":\"2030-01-01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CURRICULUM_PLAN_DATES"));
    }

    @Test
    void draftPlanOfAProgramWithStudentsStaysEditableOverHttp() throws Exception {
        String token = administrativeToken();
        Program program = new ProgramEnrollmentRaceFixtures(entityManager).cycle().program();
        entryOf(program);
        new ProgramEnrollmentRaceFixtures(entityManager).programEnrollment(program);
        long draftId = createDraftId(token, program.getId(), "{\"name\":\"Borrador\",\"validFrom\":\"2028-03-01\"}");

        mockMvc.perform(put("/curriculum-plans/{id}", draftId)
                        .contentType(MediaType.APPLICATION_JSON).header("Authorization", token).content("{\"totalCreditsRequired\":50}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCreditsRequired").value(50));
        assertThat(draftId).isPositive();
    }

    private long draftWithSubjects(String token, Program program, String validFrom) throws Exception {
        long draftId = createDraftId(token, program.getId(),
                "{\"name\":\"Nueva\",\"validFrom\":\"" + validFrom + "\"}");
        CurriculumPlan draft = curriculumPlanRepository.findById(draftId).orElseThrow();
        Subject subject = new Subject();
        subject.setStatus(SubjectStatus.ACTIVE);
        subject.setCode(TestSubjectCodes.next());
        subject.setName("Materia " + subject.getCode());
        entityManager.persist(subject);
        entityManager.flush();
        programSubjectService.addSubjectToPlan(draft.getId(), new CreateProgramSubjectRequest(
                subject.getId(), ProgramSubjectCategory.MANDATORY, 1, CurricularTerm.FIRST, 10, null, null, null));
        entityManager.flush();
        return draftId;
    }

    private void activate(String token, long planId, String body, ResultMatcher expected) throws Exception {
        MockHttpServletRequestBuilder request = post("/curriculum-plans/{id}/activate", planId).header("Authorization", token);
        if (body != null) {
            request = request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        mockMvc.perform(request).andExpect(expected);
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    @Test
    void planWithEnrolledStudentsIsReportedAsLockedWithTheStudentCount() throws Exception {
        String token = administrativeToken();
        Program program = new ProgramEnrollmentRaceFixtures(entityManager).cycle().program();
        Long planId = entryOf(program).getPlan().getId();
        new ProgramEnrollmentRaceFixtures(entityManager).programEnrollment(program);
        new ProgramEnrollmentRaceFixtures(entityManager).programEnrollment(program);
        entityManager.flush();

        mockMvc.perform(get("/curriculum-plans/{id}", planId).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.locked").value(true))
                .andExpect(jsonPath("$.enrolledStudentCount").value(2));
        mockMvc.perform(get("/programs/{id}/curriculum-plans", program.getId()).header("Authorization", token))
                .andExpect(jsonPath("$[0].locked").value(true))
                .andExpect(jsonPath("$[0].enrolledStudentCount").value(2));
    }

    @Test
    void planWithoutStudentsIsNotLocked() throws Exception {
        String token = administrativeToken();
        Program program = persistProgram();
        Long planId = entryOf(program).getPlan().getId();

        mockMvc.perform(get("/curriculum-plans/{id}", planId).header("Authorization", token))
                .andExpect(jsonPath("$.locked").value(false))
                .andExpect(jsonPath("$.enrolledStudentCount").value(0));
    }

    @Test
    void draftIsNeverLockedEvenWhenTheProgramHasStudents() throws Exception {
        String token = administrativeToken();
        Program program = new ProgramEnrollmentRaceFixtures(entityManager).cycle().program();
        entryOf(program);
        new ProgramEnrollmentRaceFixtures(entityManager).programEnrollment(program);
        long draftId = createDraftId(token, program.getId(), "{\"name\":\"Borrador\",\"validFrom\":\"2028-03-01\"}");

        mockMvc.perform(get("/curriculum-plans/{id}", draftId).header("Authorization", token))
                .andExpect(jsonPath("$.locked").value(false))
                .andExpect(jsonPath("$.enrolledStudentCount").value(0));
    }

    @Test
    void listingReportsTheSubjectCountOfEachVersionAndZeroForAnEmptyDraft() throws Exception {
        String token = administrativeToken();
        Program program = persistProgram();
        entryOf(program);
        entryOf(program);
        entryOf(program);
        long emptyDraftId = createDraftId(token, program.getId(), "{\"name\":\"Vacío\",\"validFrom\":\"2028-03-01\"}");
        long filledDraftId = draftWithSubjects(token, program, "2029-03-01");

        mockMvc.perform(get("/programs/{id}/curriculum-plans", program.getId()).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].subjectCount").value(3))
                .andExpect(jsonPath("$[1].id").value(emptyDraftId))
                .andExpect(jsonPath("$[1].subjectCount").value(0))
                .andExpect(jsonPath("$[2].id").value(filledDraftId))
                .andExpect(jsonPath("$[2].subjectCount").value(1));
        mockMvc.perform(get("/curriculum-plans/{id}", emptyDraftId).header("Authorization", token))
                .andExpect(jsonPath("$.subjectCount").value(0));
    }

    @Test
    void copiedVersionHasTheSameSubjectCountAsItsSource() throws Exception {
        String token = administrativeToken();
        Program program = persistProgram();
        Long sourceId = entryOf(program).getPlan().getId();
        entryOf(program);
        entryOf(program);
        entityManager.flush();

        String response = mockMvc.perform(post("/programs/{id}/curriculum-plans", program.getId())
                        .contentType(MediaType.APPLICATION_JSON).header("Authorization", token)
                        .content("{\"name\":\"Copia\",\"validFrom\":\"2028-03-01\",\"copyFromPlanId\":" + sourceId + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subjectCount").value(3))
                .andReturn().getResponse().getContentAsString();
        long copyId = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(get("/programs/{id}/curriculum-plans", program.getId()).header("Authorization", token))
                .andExpect(jsonPath("$[0].subjectCount").value(3))
                .andExpect(jsonPath("$[1].id").value(copyId))
                .andExpect(jsonPath("$[1].subjectCount").value(3));
    }

    private void startPlanEarlier(Long planId) {
        CurriculumPlan plan = curriculumPlanRepository.findById(planId).orElseThrow();
        plan.setValidFrom(plan.getValidFrom().minusDays(60));
        entityManager.flush();
    }

    @Test
    void activatingWithoutBodyExpiresThePreviousPlanTheDayBeforeANewOneStartingToday() throws Exception {
        String token = administrativeToken();
        Program program = persistProgram();
        Long previousId = entryOf(program).getPlan().getId();
        startPlanEarlier(previousId);
        long draftId = draftWithSubjects(token, program, today().toString());

        activate(token, draftId, null, status().isOk());

        CurriculumPlan previous = curriculumPlanRepository.findById(previousId).orElseThrow();
        assertThat(previous.getValidUntil()).isEqualTo(today().minusDays(1));
        assertThat(previous.getGraduationDeadline()).isNull();
    }

    @Test
    void activatingWithoutBodyWhenThePreviousStartsOnOrAfterTheNewOneReturns400() throws Exception {
        String token = administrativeToken();
        Program program = persistProgram();
        entryOf(program);
        long draftId = draftWithSubjects(token, program, today().toString());

        activate(token, draftId, null, status().isBadRequest());
    }

    @Test
    void activatingWithPreviousExpirationOnTheStartOfTheNewPlanReturns400() throws Exception {
        String token = administrativeToken();
        Program program = persistProgram();
        Long previousId = entryOf(program).getPlan().getId();
        startPlanEarlier(previousId);
        LocalDate start = today().plusDays(30);
        long draftId = draftWithSubjects(token, program, start.toString());

        mockMvc.perform(post("/curriculum-plans/{id}/activate", draftId)
                        .contentType(MediaType.APPLICATION_JSON).header("Authorization", token)
                        .content("{\"previousExpiresOn\":\"" + start + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CURRICULUM_PLAN_DATES"));
        activate(token, draftId, "{\"previousExpiresOn\":\"" + start.minusDays(1) + "\"}", status().isOk());
    }

    @Test
    void activatingAFuturePlanExpiresThePreviousOneTheDayBeforeItStarts() throws Exception {
        String token = administrativeToken();
        Program program = persistProgram();
        Long previousId = entryOf(program).getPlan().getId();
        LocalDate start = today().plusDays(30);
        long draftId = draftWithSubjects(token, program, start.toString());

        activate(token, draftId, null, status().isOk());

        assertThat(curriculumPlanRepository.findById(previousId).orElseThrow().getValidUntil())
                .isEqualTo(start.minusDays(1));
    }

    @Test
    void activatingWithExplicitPreviousDatesUsesThem() throws Exception {
        String token = administrativeToken();
        Program program = persistProgram();
        Long previousId = entryOf(program).getPlan().getId();
        LocalDate start = today().plusDays(30);
        long draftId = draftWithSubjects(token, program, start.toString());
        LocalDate expiresOn = today().plusDays(10);
        LocalDate deadline = today().plusDays(400);

        activate(token, draftId, "{\"previousExpiresOn\":\"" + expiresOn + "\",\"previousGraduationDeadline\":\"" + deadline + "\"}",
                status().isOk());

        CurriculumPlan previous = curriculumPlanRepository.findById(previousId).orElseThrow();
        assertThat(previous.getValidUntil()).isEqualTo(expiresOn);
        assertThat(previous.getGraduationDeadline()).isEqualTo(deadline);
    }

    @Test
    void activatingWithPreviousExpirationBeforeThePreviousStartReturns400() throws Exception {
        String token = administrativeToken();
        Program program = persistProgram();
        Long previousId = entryOf(program).getPlan().getId();
        long draftId = draftWithSubjects(token, program, today().plusDays(30).toString());
        LocalDate beforePreviousStart = curriculumPlanRepository.findById(previousId).orElseThrow().getValidFrom().minusDays(1);

        mockMvc.perform(post("/curriculum-plans/{id}/activate", draftId)
                        .contentType(MediaType.APPLICATION_JSON).header("Authorization", token)
                        .content("{\"previousExpiresOn\":\"" + beforePreviousStart + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CURRICULUM_PLAN_DATES"));
    }

    @Test
    void activatingWithPreviousDeadlineBeforeThePreviousExpirationReturns400() throws Exception {
        String token = administrativeToken();
        Program program = persistProgram();
        entryOf(program);
        long draftId = draftWithSubjects(token, program, today().plusDays(30).toString());

        mockMvc.perform(post("/curriculum-plans/{id}/activate", draftId)
                        .contentType(MediaType.APPLICATION_JSON).header("Authorization", token)
                        .content("{\"previousExpiresOn\":\"" + today().plusDays(10) + "\",\"previousGraduationDeadline\":\"" + today().plusDays(5) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CURRICULUM_PLAN_DATES"));
    }

    @Test
    void activatingTheSameDraftTwiceReturns409WithTheTransitionCode() throws Exception {
        String token = administrativeToken();
        Program program = persistProgram();
        entryOf(program);
        long draftId = draftWithSubjects(token, program, today().plusDays(30).toString());

        activate(token, draftId, null, status().isOk());
        mockMvc.perform(post("/curriculum-plans/{id}/activate", draftId).header("Authorization", token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_CURRICULUM_PLAN_TRANSITION"));
    }

    @Test
    void subdirectorCanActivateAndPreceptorCannot() throws Exception {
        Program program = persistProgram();
        entryOf(program);
        long draftId = draftWithSubjects(administrativeToken(), program, today().plusDays(30).toString());

        activate(tokenWithRole("PRECEPTOR"), draftId, null, status().isForbidden());
        activate(tokenWithRole("SUBDIRECTOR"), draftId, null, status().isOk());
    }

    @Test
    void directorIsForbiddenFromActivating() throws Exception {
        Program program = persistProgram();
        entryOf(program);
        long draftId = draftWithSubjects(administrativeToken(), program, today().plusDays(30).toString());

        activate(tokenWithRole("DIRECTOR"), draftId, null, status().isForbidden());
    }
}
