package com.red_escuela.backend.enrollment.controller;

import static com.red_escuela.backend.shared.domain.TestMoney.ars;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.billing.entity.ProgramYearBillingTemplate;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.planning.TestTemplateTerms;
import com.red_escuela.backend.billing.support.PriceFixtures;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.dto.CreateProspectRequest;
import com.red_escuela.backend.enrollment.service.PendingApplicationExpiryJob;
import com.red_escuela.backend.enrollment.support.StudentDocumentFixtures;
import com.red_escuela.backend.enrollment.usecase.programenrollmentapplication.ApproveProgramEnrollmentApplicationCommand;
import com.red_escuela.backend.enrollment.usecase.programenrollmentapplication.ApproveProgramEnrollmentApplicationUseCase;
import com.red_escuela.backend.enrollment.usecase.programenrollmentapplication.RejectProgramEnrollmentApplicationCommand;
import com.red_escuela.backend.enrollment.usecase.programenrollmentapplication.RejectProgramEnrollmentApplicationUseCase;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.testsupport.TermFixtures;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@ActiveProfiles("test")
class ProspectFunnelIT extends AbstractIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private TransactionTemplate transactions;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private JwtService jwtService;
    @Autowired private RoleRepository roleRepository;
    @Autowired private ApproveProgramEnrollmentApplicationUseCase approveApplication;
    @Autowired private RejectProgramEnrollmentApplicationUseCase rejectApplication;
    @Autowired private PendingApplicationExpiryJob expiryJob;
    @Autowired private Clock clock;

    private Long institutionId;
    private Person preceptor;
    private String token;
    private Long programId;
    private Long cohortId;

    @BeforeEach
    void createInstitutionPreceptorAndProgram() {
        transactions.executeWithoutResult(status -> {
            Institution institution = new Institution();
            institution.setName("Instituto de prueba");
            entityManager.persist(institution);
            institutionId = institution.getId();
            preceptor = persistPerson("PRECEPTOR");
            token = jwtService.generateAccessToken(preceptor);
            persistProgramAndCohort();
        });
    }

    @Test
    void startingAnApplicationMovesTheProspectToApplicationSubmittedAndIsIdempotent() throws Exception {
        Long studentId = createProspect();

        startApplication(studentId).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.alreadyExisted").value(false))
                .andExpect(jsonPath("$.followUp.stage").value("APPLICATION_SUBMITTED"));
        startApplication(studentId).andExpect(status().isOk())
                .andExpect(jsonPath("$.alreadyExisted").value(true));

        assertThat(jdbc.queryForObject("select count(*) from program_enrollment_application where student_id = ?",
                Integer.class, studentId)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'PROSPECT_APPLICATION_STARTED' and entity_id = ?",
                Integer.class, studentId)).isEqualTo(1);
    }

    @Test
    void approvingTheApplicationEnrollsTheProspectAndKeepsItVisibleInTheFunnel() throws Exception {
        Long studentId = createProspect();
        Long applicationId = startApplicationAndGetId(studentId);
        confirmWithDocuments(studentId);

        transactions.executeWithoutResult(status -> approveApplication
                .approve(new ApproveProgramEnrollmentApplicationCommand(applicationId, preceptor)));

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(stageOf(studentId)).isEqualTo("ENROLLED"));
        mockMvc.perform(get("/prospects").param("stage", "ENROLLED").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[?(@.id == " + studentId + ")].stage").value("ENROLLED"));
        mockMvc.perform(get("/prospects/{id}/follow-up", studentId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stage").value("ENROLLED"));
        mockMvc.perform(get("/prospects/{id}/contacts", studentId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].type").value("NOTE"))
                .andExpect(jsonPath("$.items[0].authorPersonId").doesNotExist());
        change(studentId, "{\"stage\":\"CONTACTED\",\"version\":" + versionOf(studentId) + "}").andExpect(status().isConflict());
    }

    @Test
    void rejectingTheApplicationReturnsTheProspectToContactedWithASystemContact() throws Exception {
        Long studentId = createProspect();
        Long applicationId = startApplicationAndGetId(studentId);

        transactions.executeWithoutResult(status -> rejectApplication
                .reject(new RejectProgramEnrollmentApplicationCommand(applicationId, preceptor, "Falta documentación")));

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(stageOf(studentId)).isEqualTo("CONTACTED"));
        mockMvc.perform(get("/prospects/{id}/contacts", studentId).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.items[0].note").value(org.hamcrest.Matchers.containsString("Falta documentación")));
    }

    @Test
    void markingAProspectAsLostRequiresAReasonAndItCanBeReopened() throws Exception {
        Long studentId = createProspect();

        change(studentId, "{\"stage\":\"LOST\",\"version\":0}").andExpect(status().isBadRequest());
        change(studentId, "{\"stage\":\"LOST\",\"lossReason\":\"COST\",\"version\":0}").andExpect(status().isOk())
                .andExpect(jsonPath("$.stage").value("LOST"))
                .andExpect(jsonPath("$.lossReason").value("COST"));
        change(studentId, "{\"stage\":\"CONTACTED\",\"version\":" + versionOf(studentId) + "}").andExpect(status().isOk())
                .andExpect(jsonPath("$.stage").value("CONTACTED"))
                .andExpect(jsonPath("$.lossReason").doesNotExist());
        change(studentId, "{\"stage\":\"ENROLLED\",\"version\":" + versionOf(studentId) + "}").andExpect(status().isBadRequest());
    }

    @Test
    void summaryCountsMatchTheFilteredListsForEveryStage() throws Exception {
        Long lost = createProspect();
        change(lost, "{\"stage\":\"LOST\",\"lossReason\":\"SCHEDULE\",\"version\":0}").andExpect(status().isOk());
        Long submitted = createProspect();
        startApplication(submitted).andExpect(status().isOk());
        createProspect();

        JsonNode summary = objectMapper.readTree(mockMvc.perform(get("/prospects/summary")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.byStage.length()").value(7))
                .andReturn().getResponse().getContentAsString());

        long total = 0;
        for (JsonNode stageCount : summary.get("byStage")) {
            String stage = stageCount.get("stage").asString();
            JsonNode page = objectMapper.readTree(mockMvc.perform(get("/prospects").param("stage", stage).param("size", "1")
                            .header("Authorization", "Bearer " + token))
                    .andReturn().getResponse().getContentAsString());
            assertThat(stageCount.get("total").asLong()).as(stage).isEqualTo(page.get("totalElements").asLong());
            total += stageCount.get("total").asLong();
        }
        assertThat(summary.get("total").asLong()).isEqualTo(total);
        assertThat(summary.get("lossReasons").toString()).contains("SCHEDULE");
        assertThat(summary.get("registeredByMonth").size()).isEqualTo(6);
    }

    @Test
    void summaryRequiresTheReadPermission() throws Exception {
        String studentToken = jwtService.generateAccessToken(transactions.execute(status -> persistPerson("ALUMNO")));

        mockMvc.perform(get("/prospects/summary").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void applicationPendingForMoreThanThirtyDaysExpiresAndReturnsTheProspectToContacted() throws Exception {
        Long studentId = createProspect();
        Long applicationId = startApplicationAndGetId(studentId);
        backdate(applicationId, 31);

        expiryJob.expireOlderThanConfiguredDays();

        assertThat(statusOf(applicationId)).isEqualTo("EXPIRED");
        assertThat(stageOf(studentId)).isEqualTo("CONTACTED");
        mockMvc.perform(get("/prospects/{id}/contacts", studentId).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.items[0].note").value(org.hamcrest.Matchers.containsString("venció")));
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'PROSPECT_FOLLOW_UP_CHANGED' and entity_id = ?",
                Integer.class, studentId)).isEqualTo(1);
    }

    @Test
    void applicationYoungerThanThirtyDaysIsNotExpired() throws Exception {
        Long studentId = createProspect();
        Long applicationId = startApplicationAndGetId(studentId);
        backdate(applicationId, 29);

        expiryJob.expireOlderThanConfiguredDays();

        assertThat(statusOf(applicationId)).isEqualTo("PENDING");
        assertThat(stageOf(studentId)).isEqualTo("APPLICATION_SUBMITTED");
    }

    @Test
    void runningTheExpiryTwiceDoesNotDuplicateTheContactOrTheAudit() throws Exception {
        Long studentId = createProspect();
        Long applicationId = startApplicationAndGetId(studentId);
        backdate(applicationId, 40);

        expiryJob.expireOlderThanConfiguredDays();
        expiryJob.expireOlderThanConfiguredDays();

        assertThat(jdbc.queryForObject("select count(*) from person_contact_note n join student s on s.person_id = n.person_id where s.id = ?",
                Integer.class, studentId)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'PROSPECT_FOLLOW_UP_CHANGED' and entity_id = ?",
                Integer.class, studentId)).isEqualTo(1);
    }

    @Test
    void expiringAnApplicationDoesNotTouchAProspectThatMovedToAnotherStage() throws Exception {
        Long studentId = createProspect();
        Long applicationId = startApplicationAndGetId(studentId);
        change(studentId, "{\"stage\":\"LOST\",\"lossReason\":\"COST\",\"version\":" + versionOf(studentId) + "}")
                .andExpect(status().isOk());
        backdate(applicationId, 45);

        expiryJob.expireOlderThanConfiguredDays();

        assertThat(statusOf(applicationId)).isEqualTo("EXPIRED");
        assertThat(stageOf(studentId)).isEqualTo("LOST");
        assertThat(jdbc.queryForObject("select count(*) from person_contact_note n join student s on s.person_id = n.person_id where s.id = ?",
                Integer.class, studentId)).isZero();
    }

    private void backdate(Long applicationId, int days) {
        jdbc.update("update program_enrollment_application set requested_at = ? where id = ?",
                LocalDateTime.now(clock).minusDays(days), applicationId);
    }

    private String statusOf(Long applicationId) {
        return jdbc.queryForObject("select status from program_enrollment_application where id = ?", String.class, applicationId);
    }

    @Test
    void givenProspectWithoutApplication_whenReadingFollowUpAndList_thenInterestIsNull() throws Exception {
        Long studentId = createProspect();

        mockMvc.perform(get("/prospects/{id}/follow-up", studentId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.programId").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.programCohortId").value(org.hamcrest.Matchers.nullValue()));
        mockMvc.perform(get("/prospects").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[?(@.id == " + studentId + ")].programId").value(org.hamcrest.Matchers.contains((Object) null)));
    }

    @Test
    void givenProspectWithApplication_whenReadingFollowUpListAndChanging_thenProgramAndCohortOfInterestAreReturned() throws Exception {
        Long studentId = createProspect();
        startApplication(studentId).andExpect(status().isOk())
                .andExpect(jsonPath("$.followUp.programId").value(programId))
                .andExpect(jsonPath("$.followUp.programCohortId").value(cohortId));

        mockMvc.perform(get("/prospects/{id}/follow-up", studentId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.programId").value(programId))
                .andExpect(jsonPath("$.programCohortId").value(cohortId));
        mockMvc.perform(get("/prospects").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[?(@.id == " + studentId + ")].programId").value(programId.intValue()))
                .andExpect(jsonPath("$.items[?(@.id == " + studentId + ")].programCohortId").value(cohortId.intValue()));
        change(studentId, "{\"stage\":\"CONTACTED\",\"version\":" + versionOf(studentId) + "}").andExpect(status().isOk())
                .andExpect(jsonPath("$.programId").value(programId));
    }

    private ResultActions startApplication(Long studentId) throws Exception {
        return mockMvc.perform(post("/prospects/{id}/applications", studentId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"programId\":" + programId + ",\"cohortId\":" + cohortId + "}"));
    }

    private Long startApplicationAndGetId(Long studentId) throws Exception {
        String body = startApplication(studentId).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("applicationId").asLong();
    }

    private ResultActions change(Long studentId, String body) throws Exception {
        return mockMvc.perform(put("/prospects/{id}/follow-up", studentId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private String stageOf(Long studentId) {
        return jdbc.queryForObject("select stage from prospect_follow_up where student_id = ?", String.class, studentId);
    }

    private long versionOf(Long studentId) {
        return jdbc.queryForObject("select version from prospect_follow_up where student_id = ?", Long.class, studentId);
    }

    private Long createProspect() throws Exception {
        String response = mockMvc.perform(post("/prospects/by-staff")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateProspectRequest("Ana", "Paz",
                                "funnel-" + UUID.randomUUID() + "@example.com", "1155550000", institutionId))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long studentId = objectMapper.readTree(response).get("id").asLong();
        jdbc.update("update person set dni = ? where id = (select person_id from student where id = ?)",
                Long.toString(Math.abs(UUID.randomUUID().getMostSignificantBits() % 90_000_000L) + 10_000_000L), studentId);
        return studentId;
    }

    private void confirmWithDocuments(Long studentId) {
        transactions.executeWithoutResult(status -> {
            Student student = entityManager.find(Student.class, studentId);
            StudentDocumentFixtures.persistAllRequiredDocuments(entityManager, student);
        });
        jdbc.update("update student set onboarding_status = 'CONFIRMADO' where id = ?", studentId);
    }

    private void persistProgramAndCohort() {
        Program program = new Program();
        program.setVisibleInCatalog(true);
        program.setName("Carrera " + System.nanoTime());
        program.setTotalYears(3);
        program.setTotalCreditsRequired(0);
        entityManager.persist(program);
        com.red_escuela.backend.billing.support.PriceFixtures.persistProgramCatalogPrices(program.getId());
        Person director = persistPerson("PRECEPTOR");
        Term term = TermFixtures.newTerm();
        term.setYear(2026);
        term.setStatus(StatusType.ACTIVE);
        entityManager.persist(term);
        ProgramYearBillingTemplate template = new ProgramYearBillingTemplate();
        template.setProgram(program);
        template.setTerm(term);
        TestTemplateTerms.setRecurringFeeInvoicesCount(template, 10);
        template.setCreatedByPersonId(director.getId());
        entityManager.persist(template);
        TestTemplateTerms.publish(entityManager, template);
        ProgramCohort cohort = new ProgramCohort();
        cohort.markOpened(LocalDateTime.of(2000, 1, 1, 0, 0));
        cohort.setTemplateId(template.getId());
        cohort.setProgramId(program.getId());
        cohort.setTermId(term.getId());
        cohort.setIntake(CohortIntake.FIRST);
        cohort.setAdmissionStart(LocalDate.now().minusDays(30));
        cohort.setAdmissionEnd(LocalDate.now().plusDays(30));
        cohort.setCursadaStart(LocalDate.now());
        cohort.setCreatedBy(director);
        entityManager.persist(cohort);
        PriceFixtures.persistPriceVersion(program.getId(), null, FeeType.ENROLLMENT_FEE, "Matrícula de prueba",
                ars(BigDecimal.valueOf(50000)), LocalDate.now().minusDays(1), director.getId());
        entityManager.flush();
        programId = program.getId();
        cohortId = cohort.getId();
    }

    private Person persistPerson(String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Person person = new Person();
        person.setUsername(roleName.toLowerCase() + suffix);
        person.setDni(Long.toString(Math.abs((long) suffix.hashCode())));
        person.setName("Persona");
        person.setLastname(roleName);
        person.setEmail(roleName.toLowerCase() + suffix + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        Role role = roleRepository.findByName(roleName).orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        return person;
    }
}
