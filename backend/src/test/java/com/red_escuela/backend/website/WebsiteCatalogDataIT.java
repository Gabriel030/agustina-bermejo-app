package com.red_escuela.backend.website;

import com.red_escuela.backend.academicstructure.domain.CatalogArea;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.TeachingMode;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.pricing.domain.Price;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.platform.infrastructure.FeatureSnapshotHolder;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.testsupport.JdbcCurriculumPlans;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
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

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class WebsiteCatalogDataIT extends AbstractIntegrationTest {

    private static final String SETTINGS = "/website/settings";
    private static final String CATALOG = "/integrations/web/v1/catalog";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private TransactionTemplate transactions;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private FeatureSnapshotHolder snapshotHolder;

    private String adminToken;
    private String directorToken;
    private String teacherToken;
    private Person director;
    private String programName;
    private Long programId;
    private String billingMode;

    @BeforeEach
    void enableTheModuleAndPublishAProgram() {
        director = transactions.execute(status -> persistPerson("DIRECTOR"));
        directorToken = bearer(director);
        teacherToken = bearer(transactions.execute(status -> persistPerson("DOCENTE")));
        adminToken = bearer(transactions.execute(status -> persistPerson("PLATFORM_ADMIN")));
        switchWebsite(true);
        billingMode = jdbc.queryForObject("select mode from platform_feature where code = 'BILLING'", String.class);
        programName = "Vitrina " + UUID.randomUUID();
        programId = transactions.execute(status -> persistProgram(programName));
        publishPrice(FeeType.MONTHLY_INSTALLMENT, "15000.00");
        publishPrice(FeeType.ENROLLMENT_FEE, "8000.00");
    }

    @AfterEach
    void restoreSeedState() {
        jdbc.update("delete from website_settings");
        jdbc.update("delete from service_api_key");
        jdbc.update("update program set visible_in_catalog = false where name like 'Vitrina %'");
        jdbc.update("update platform_feature set enabled = ?, mode = ? where code = 'BILLING'",
                !"OFF".equals(billingMode), billingMode);
        switchWebsite(false);
    }

    @Test
    void directorEditsSettingsAndCatalogPublishesThem() throws Exception {
        mockMvc.perform(get(SETTINGS).header("Authorization", directorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.configured").value(false))
                .andExpect(jsonPath("$.showPrices").value(false));

        saveSettings(false).andExpect(status().isOk()).andExpect(jsonPath("$.configured").value(true));

        readCatalog(issueKey())
                .andExpect(jsonPath("$.site.name").value("Instituto de prueba"))
                .andExpect(jsonPath("$.site.tagline").value("Carreras y cursos"))
                .andExpect(jsonPath("$.site.contact.whatsappNumber").value("5491100000000"))
                .andExpect(jsonPath("$.site.contact.officeHours.length()").value(2))
                .andExpect(jsonPath("$.site.contact.social.length()").value(1))
                .andExpect(jsonPath("$.site.contact.social[0].network").value("instagram"));
    }

    @Test
    void settingsRequirePermission() throws Exception {
        mockMvc.perform(get(SETTINGS).header("Authorization", teacherToken)).andExpect(status().isForbidden());
        mockMvc.perform(put(SETTINGS).header("Authorization", teacherToken).contentType(MediaType.APPLICATION_JSON)
                .content(settingsBody(true))).andExpect(status().isForbidden());
    }

    @Test
    void invalidSettingsAreRejected() throws Exception {
        mockMvc.perform(put(SETTINGS).header("Authorization", directorToken).contentType(MediaType.APPLICATION_JSON)
                        .content(settingsBody(true).replace("5491100000000", "+54 9 11")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put(SETTINGS).header("Authorization", directorToken).contentType(MediaType.APPLICATION_JSON)
                        .content(settingsBody(true).replace("https://plataforma.example.com", "javascript:alert(1)")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void disabledModuleHidesSettings() throws Exception {
        switchWebsite(false);

        mockMvc.perform(get(SETTINGS).header("Authorization", directorToken)).andExpect(status().isNotFound());
    }

    @Test
    void catalogOmitsPricesWhenShowPricesIsOff() throws Exception {
        saveSettings(false);

        readCatalog(issueKey()).andExpect(jsonPath(offering() + ".price").value(org.hamcrest.Matchers.contains(org.hamcrest.Matchers.nullValue())));
    }

    @Test
    void catalogIncludesPricesWhenBillingIsOff() throws Exception {
        saveSettings(true);
        jdbc.update("update platform_feature set enabled = false, mode = 'OFF' where code = 'BILLING'");
        snapshotHolder.refresh();

        readCatalog(issueKey())
                .andExpect(jsonPath(offering() + ".price.installment.amount").value("15000.00"))
                .andExpect(jsonPath(offering() + ".price.installment.currency").value("ARS"))
                .andExpect(jsonPath(offering() + ".price.enrollmentFee.amount").value("8000.00"));
    }

    @Test
    void programExposesCohortStartDateAndOpenAdmission() throws Exception {
        JdbcCurriculumPlans.openCohortIdOf(jdbc, programId);

        readCatalog(issueKey())
                .andExpect(jsonPath(offering() + ".availability.status").value("OPEN"))
                .andExpect(jsonPath(offering() + ".startDates[0].date").value(LocalDate.now().toString()));
    }

    @Test
    void programWithoutCohortHasNoAvailability() throws Exception {
        readCatalog(issueKey())
                .andExpect(jsonPath(offering() + ".availability").value(org.hamcrest.Matchers.contains(org.hamcrest.Matchers.nullValue())));
    }

    @Test
    void studyPlanListsSubjectsWithTheirPrerequisites() throws Exception {
        Long planId = JdbcCurriculumPlans.planIdOf(jdbc, programId);
        Long first = insertPlanSubject(planId, "Anatomía " + programId, "A", 1);
        Long second = insertPlanSubject(planId, "Fisiología " + programId, "F", 2);
        jdbc.update("insert into program_subject_prerequisite (program_subject_id, prerequisite_program_subject_id, requirement_type, "
                + "exam_requirement_type, promotion_requirement_type) values (?, ?, 'APPROVED', 'APPROVED', 'APPROVED')", second, first);

        readCatalog(issueKey())
                .andExpect(jsonPath(offering() + ".studyPlan[0].subject").value("Anatomía " + programId))
                .andExpect(jsonPath(offering() + ".studyPlan[0].year").value(1))
                .andExpect(jsonPath(offering() + ".studyPlan[1].requires[0]").value("Anatomía " + programId));
    }

    @Test
    void unchangedCatalogReturnsNotModified() throws Exception {
        String secret = issueKey();
        String etag = readCatalog(secret).andExpect(status().isOk()).andReturn().getResponse().getHeader("ETag");
        assertThat(etag).isNotBlank();

        mockMvc.perform(get(CATALOG).header("X-Api-Key", secret).header("If-None-Match", etag))
                .andExpect(status().isNotModified());

        saveSettings(false);
        mockMvc.perform(get(CATALOG).header("X-Api-Key", secret).header("If-None-Match", etag))
                .andExpect(status().isOk());
    }

    private String offering() {
        return "$.offerings[?(@.name == '" + programName + "')]";
    }

    private Long insertPlanSubject(Long planId, String name, String codePrefix, int year) {
        Long subjectId = jdbc.queryForObject("insert into subject (name, code, status, max_final_exam_attempts) "
                + "values (?, ?, 'ACTIVE', 3) returning id", Long.class, name, codePrefix + (programId % 1000));
        return jdbc.queryForObject("insert into program_subject (program_id, plan_id, subject_id, curricular_year, credits, category) "
                + "values (?, ?, ?, ?, 0, 'MANDATORY') returning id", Long.class, programId, planId, subjectId, year);
    }

    private void publishPrice(FeeType fee, String amount) {
        transactions.executeWithoutResult(status -> {
            LocalDate today = LocalDate.now();
            Price price = Price.forProgram(programId, fee, Currency.ARS, "Precio");
            price.publishPriceVersion(NonNegativeMoney.of(new BigDecimal(amount), Currency.ARS), null, today,
                    "inicial", director.getId(), true, today, Instant.now());
            entityManager.persist(price);
        });
    }

    private ResultActions saveSettings(boolean showPrices) throws Exception {
        return mockMvc.perform(put(SETTINGS).header("Authorization", directorToken)
                .contentType(MediaType.APPLICATION_JSON).content(settingsBody(showPrices)));
    }

    private static String settingsBody(boolean showPrices) {
        return """
                {"siteName":"Instituto de prueba","tagline":"Carreras y cursos",
                 "platformUrl":"https://plataforma.example.com","showPrices":%s,"fewPlacesThreshold":5,
                 "whatsappNumber":"5491100000000","officeHours":["Lunes a viernes","Sábados"],
                 "instagramUrl":"https://www.instagram.com/example/"}
                """.formatted(showPrices);
    }

    private String issueKey() throws Exception {
        String body = mockMvc.perform(post("/platform/website/service-keys").header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"web\",\"scope\":\"CATALOG_READ\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.secret");
    }

    private ResultActions readCatalog(String secret) throws Exception {
        return mockMvc.perform(get(CATALOG).header("X-Api-Key", secret));
    }

    private String bearer(Person person) {
        return "Bearer " + jwtService.generateAccessToken(person);
    }

    private void switchWebsite(boolean enabled) {
        jdbc.update("update platform_feature set enabled = ? where code = 'WEBSITE'", enabled);
        snapshotHolder.refresh();
    }

    private Long persistProgram(String name) {
        Program program = Program.builder().name(name).currency(Currency.ARS).status(StatusType.ACTIVE)
                .teachingMode(TeachingMode.values()[0]).totalYears(3).build();
        program.changeCatalogVisibility(true, CatalogArea.values()[0], LocalDateTime.now());
        entityManager.persist(program);
        entityManager.flush();
        return program.getId();
    }

    private Person persistPerson(String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        String suffix = UUID.randomUUID().toString();
        person.setUsername(roleName.toLowerCase() + "." + suffix);
        person.setEmail(roleName.toLowerCase() + "." + suffix + "@example.com");
        person.setName("Persona");
        person.setLastname("Web");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        Role role = roleRepository.findByName(roleName).orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }
}
