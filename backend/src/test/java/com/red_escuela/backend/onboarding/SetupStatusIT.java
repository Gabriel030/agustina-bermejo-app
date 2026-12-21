package com.red_escuela.backend.onboarding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.academicstructure.domain.CurricularTerm;
import com.red_escuela.backend.academicstructure.dto.CreateProgramTermCohortRequest;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.usecase.cohort.CreateProgramTermCohortUseCase;
import com.red_escuela.backend.academicstructure.usecase.cohort.OpenProgramCohortUseCase;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.platform.infrastructure.FeatureSnapshotHolder;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.testsupport.AcademicReproductionFixtures;
import com.red_escuela.backend.testsupport.HolidayFixtures;
import com.red_escuela.backend.testsupport.PreceptorTestFactory;
import com.red_escuela.backend.testsupport.TermFixtures;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@SpringBootTest
@ActiveProfiles("test")
class SetupStatusIT extends AbstractIntegrationTest {

    private static final List<String> MODAL_ORDER = List.of("team", "holidays", "subjects", "program", "plan", "people", "term",
            "rooms", "cohort", "cycle", "approve", "eval", "prec", "open", "import");

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private TransactionTemplate transactions;
    @Autowired private EntityManager entityManager;
    @Autowired private Clock clock;
    @Autowired private FeatureSnapshotHolder snapshotHolder;
    @Autowired private PreceptorTestFactory people;
    @Autowired private CreateProgramTermCohortUseCase createCohort;
    @Autowired private OpenProgramCohortUseCase openCohort;

    @AfterEach
    void restoreBillingFull() {
        SecurityContextHolder.clearContext();
        jdbc.update("update platform_feature set enabled = true, mode = 'FULL', version = 0 where code = 'BILLING'");
        snapshotHolder.refresh();
    }

    @Test
    void studentsAndTeachersAreForbiddenAndAnonymousIsUnauthorized() throws Exception {
        mockMvc.perform(get("/onboarding/setup-status")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/onboarding/setup-status").with(user("1").roles("ALUMNO"))).andExpect(status().isForbidden());
        mockMvc.perform(get("/onboarding/setup-status").with(user("1").roles("DOCENTE"))).andExpect(status().isForbidden());
    }

    @Test
    void directorSeesTheFifteenStepsInTheOrderOfTheModal() throws Exception {
        assertThat(stepIds(statusFor("DIRECTOR"))).containsExactlyElementsOf(MODAL_ORDER);
    }

    @Test
    void administrativeStaffAndSubdirectorSeeEveryStepTheyCanQuery() throws Exception {
        assertThat(stepIds(statusFor("ADMINISTRATIVO"))).doesNotContain("import");
        assertThat(stepIds(statusFor("ADMINISTRATIVO"))).contains("team", "people", "eval", "prec");
        assertThat(stepIds(statusFor("SUBDIRECTOR", "ADMINISTRATIVO"))).containsExactlyElementsOf(stepIds(statusFor("ADMINISTRATIVO")));
    }

    @Test
    void preceptorGetsNoDataForStepsItCannotQuery() throws Exception {
        JsonNode body = statusFor("PRECEPTOR");

        assertThat(stepIds(body)).doesNotContain("team", "people", "eval", "prec", "import");
        assertThat(stepIds(body)).contains("holidays", "subjects", "program", "plan", "term", "rooms", "cohort", "cycle", "approve", "open");
    }

    @Test
    void holidaysAreDoneOnlyWithTheMinimumFromTheCurrentYear() throws Exception {
        int year = LocalDate.now(clock).getYear();
        jdbc.update("delete from holiday");
        insertHolidays(year, 4);

        JsonNode withFour = step(statusFor("DIRECTOR"), "holidays");
        assertThat(withFour.get("done").asBoolean()).isFalse();
        assertThat(withFour.get("count").asInt()).isEqualTo(4);

        insertHolidays(year, 5);

        JsonNode withFive = step(statusFor("DIRECTOR"), "holidays");
        assertThat(withFive.get("done").asBoolean()).isTrue();
        assertThat(withFive.get("count").asInt()).isEqualTo(5);
    }

    @Test
    void holidaysOfPastYearsDoNotCount() throws Exception {
        jdbc.update("delete from holiday");
        insertHolidays(LocalDate.now(clock).getYear() - 1, 5);

        JsonNode holidays = step(statusFor("DIRECTOR"), "holidays");

        assertThat(holidays.get("done").asBoolean()).isFalse();
        assertThat(holidays.get("count").asInt()).isZero();
    }

    @Test
    void holidaysOfFutureYearsCountButDoNotCompleteTheCurrentYear() throws Exception {
        jdbc.update("delete from holiday");
        insertHolidays(LocalDate.now(clock).getYear() + 1, 5);

        JsonNode holidays = step(statusFor("DIRECTOR"), "holidays");

        assertThat(holidays.get("done").asBoolean()).isFalse();
        assertThat(holidays.get("count").asInt()).isEqualTo(5);
    }

    @Test
    void planCountsOnlyTheSubjectsOfActivePlans() throws Exception {
        long before = count("plan");
        long subjectsBefore = count("subjects");
        transactions.executeWithoutResult(status -> {
            AcademicReproductionFixtures fixtures = new AcademicReproductionFixtures(entityManager);
            fixtures.programSubject(fixtures.program("Carrera plan " + System.nanoTime()), fixtures.subject("Materia plan"), 1, CurricularTerm.FIRST);
        });

        assertThat(count("plan")).isEqualTo(before + 1);
        assertThat(count("subjects")).isEqualTo(subjectsBefore + 1);
        assertThat(step(statusFor("DIRECTOR"), "plan").get("done").asBoolean()).isTrue();
    }

    @Test
    void subjectsPendingApprovalAreNotCounted() throws Exception {
        long before = count("subjects");
        transactions.executeWithoutResult(status -> {
            Subject subject = new AcademicReproductionFixtures(entityManager).subject("Materia pendiente");
            subject.setStatus(com.red_escuela.backend.academicstructure.entity.SubjectStatus.PENDING_APPROVAL);
        });

        assertThat(count("subjects")).isEqualTo(before);
    }

    @Test
    void cohortsAreCountedWhileBillingIsOff() throws Exception {
        switchBillingToOff();
        long before = count("cohort");
        Long[] ids = persistProgramTermAndActor();

        createCohort.createProgramTermCohort(ids[0], ids[1], cohortRequest(List.of(people.createPreceptorId())));

        assertThat(count("cohort")).isEqualTo(before + 1);
        assertThat(step(statusFor("DIRECTOR"), "cohort").get("done").asBoolean()).isTrue();
    }

    @Test
    void openCohortsAreCountedSeparatelyFromCreatedOnes() throws Exception {
        switchBillingToOff();
        long openBefore = count("open");
        long cohortsBefore = count("cohort");
        Long[] ids = persistProgramTermAndActor();
        Long cohortId = createCohort.createProgramTermCohort(ids[0], ids[1], cohortRequest(List.of(people.createPreceptorId()))).id();

        assertThat(count("open")).isEqualTo(openBefore);
        openCohort.openProgramCohort(cohortId);

        assertThat(count("open")).isEqualTo(openBefore + 1);
        assertThat(count("cohort")).isEqualTo(cohortsBefore + 1);
    }

    @Test
    void onlyApprovedCyclesCountAsApproved() throws Exception {
        long cyclesBefore = count("cycle");
        long approvedBefore = count("approve");
        transactions.executeWithoutResult(status -> {
            persistCycle(AcademicOfferingCycleStatus.DRAFT);
            persistCycle(AcademicOfferingCycleStatus.PENDING_APPROVAL);
            persistCycle(AcademicOfferingCycleStatus.APPROVED);
        });

        assertThat(count("cycle")).isEqualTo(cyclesBefore + 3);
        assertThat(count("approve")).isEqualTo(approvedBefore + 1);
    }

    @Test
    void sectionsOfUnapprovedCyclesAreLeftOutOfTheEvaluationAndPreceptorSteps() throws Exception {
        long evalBefore = count("eval");
        long preceptorBefore = count("prec");
        transactions.executeWithoutResult(status -> {
            AcademicReproductionFixtures fixtures = new AcademicReproductionFixtures(entityManager);
            SubjectSection section = fixtures.section(fixtures.subject("Materia ciclo borrador"), fixtures.openTerm(), fixtures.scheme(1, 1, false));
            section.setAcademicOfferingCycle(persistCycle(AcademicOfferingCycleStatus.DRAFT));
        });

        assertThat(count("eval")).isEqualTo(evalBefore);
        assertThat(count("prec")).isEqualTo(preceptorBefore);
    }

    @Test
    void approvedSectionWithoutPreceptorIsCountedUntilOneIsAssigned() throws Exception {
        long before = count("prec");
        Long[] sectionId = new Long[1];
        transactions.executeWithoutResult(status -> {
            AcademicReproductionFixtures fixtures = new AcademicReproductionFixtures(entityManager);
            sectionId[0] = fixtures.section(fixtures.subject("Materia sin preceptor"), fixtures.openTerm(), null).getId();
        });

        assertThat(count("prec")).isEqualTo(before + 1);
        assertThat(step(statusFor("DIRECTOR"), "prec").get("done").asBoolean()).isFalse();

        Long preceptorId = people.createPreceptorId();
        jdbc.update("insert into preceptor_assignment (person_id, subject_section_id, created_by, created_at) values (?, ?, ?, now())",
                preceptorId, sectionId[0], preceptorId);

        assertThat(count("prec")).isEqualTo(before);
    }

    @Test
    void approvedEvaluationCountsOnlySectionsWhoseEvaluationWasApproved() throws Exception {
        long before = count("eval");
        transactions.executeWithoutResult(status -> {
            AcademicReproductionFixtures fixtures = new AcademicReproductionFixtures(entityManager);
            Term term = fixtures.openTerm();
            fixtures.section(fixtures.subject("Materia con evaluación"), term, fixtures.scheme(1, 1, false));
            fixtures.section(fixtures.subject("Materia sin evaluación"), term, null);
        });

        assertThat(count("eval")).isEqualTo(before + 1);
        assertThat(step(statusFor("DIRECTOR"), "eval").get("done").asBoolean()).isFalse();
    }

    @Test
    void onlySealedImportBatchesCount() throws Exception {
        long before = count("import");
        Long institutionId = transactions.execute(status -> new AcademicReproductionFixtures(entityManager).institution().getId());
        Long creatorId = people.createPersonWithRole("DIRECTOR");
        for (String batchStatus : List.of("DRAFT", "COMMITTED", "SEALED")) {
            jdbc.update("insert into import_batch (name, status, institution_id, created_by_person_id, created_at, version) values (?, ?, ?, ?, now(), 0)",
                    "Lote " + batchStatus, batchStatus, institutionId, creatorId);
        }

        assertThat(count("import")).isEqualTo(before + 1);
        assertThat(step(statusFor("DIRECTOR"), "import").get("done").asBoolean()).isTrue();
    }

    @Test
    void teamAndPeopleCountActiveStaffByRole() throws Exception {
        long teamBefore = count("team");
        long peopleBefore = count("people");

        people.createPersonWithRole("ADMINISTRATIVO");
        people.createPersonWithRole("SUBDIRECTOR");
        people.createPersonWithRole("DOCENTE");
        people.createPreceptorId();
        Long withdrawn = people.createPersonWithRole("ADMINISTRATIVO");
        jdbc.update("update person set status = 'INACTIVE' where id = ?", withdrawn);

        assertThat(count("team")).isEqualTo(teamBefore + 2);
        assertThat(count("people")).isEqualTo(peopleBefore + 2);
    }

    @Test
    void responseCarriesTheCurrentBillingMode() throws Exception {
        switchBillingToOff();

        assertThat(statusFor("DIRECTOR").get("billingMode").asString()).isEqualTo("OFF");
    }

    private long count(String stepId) throws Exception {
        return step(statusFor("DIRECTOR"), stepId).get("count").asLong();
    }

    private JsonNode statusFor(String... roles) throws Exception {
        String body = mockMvc.perform(get("/onboarding/setup-status").with(user("1").roles(roles)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body);
    }

    private static JsonNode step(JsonNode body, String id) {
        for (JsonNode step : body.get("steps")) {
            if (step.get("id").asString().equals(id)) {
                return step;
            }
        }
        throw new AssertionError("step " + id + " missing");
    }

    private static List<String> stepIds(JsonNode body) {
        List<String> ids = new ArrayList<>();
        body.get("steps").forEach(step -> ids.add(step.get("id").asString()));
        return ids;
    }

    private void insertHolidays(int year, int howMany) {
        for (int day = 1; day <= howMany; day++) {
            jdbc.update("insert into holiday (date, description, name, type) values (?, 'Fixture', 'Fixture', 'NATIONAL') on conflict do nothing",
                    LocalDate.of(year, 1, day));
        }
    }

    private void switchBillingToOff() {
        jdbc.update("update platform_feature set enabled = false, mode = 'OFF' where code = 'BILLING'");
        snapshotHolder.refresh();
    }

    private AcademicOfferingCycle persistCycle(AcademicOfferingCycleStatus cycleStatus) {
        AcademicOfferingCycle cycle = new AcademicOfferingCycle();
        cycle.setTerm(TermFixtures.newTerm());
        entityManager.persist(cycle.getTerm());
        cycle.setProgram(new AcademicReproductionFixtures(entityManager).program("Carrera ciclo " + System.nanoTime()));
        cycle.setStatus(cycleStatus);
        Person creator = entityManager.find(Person.class, people.createPersonWithRole("DIRECTOR"));
        cycle.setCreatedBy(creator);
        cycle.setCreatedAt(LocalDateTime.now());
        entityManager.persist(cycle);
        return cycle;
    }

    private static CreateProgramTermCohortRequest cohortRequest(List<Long> responsible) {
        return new CreateProgramTermCohortRequest(CohortIntake.FIRST, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 2, 1), LocalDate.of(2027, 3, 1), responsible);
    }

    private Long[] persistProgramTermAndActor() {
        return transactions.execute(status -> {
            Program program = new Program();
            program.setName("Carrera " + System.nanoTime());
            program.setTotalYears(3);
            program.setTotalCreditsRequired(100);
            entityManager.persist(program);
            Term term = TermFixtures.newTerm();
            term.setYear(2026);
            entityManager.persist(term);
            HolidayFixtures.ensureHolidaysLoaded(entityManager, 2026, 2026);
            SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("1", null, "ROLE_ADMINISTRATIVO"));
            return new Long[] {program.getId(), term.getId()};
        });
    }
}
