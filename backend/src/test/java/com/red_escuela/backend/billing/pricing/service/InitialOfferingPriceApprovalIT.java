package com.red_escuela.backend.billing.pricing.service;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.api.PublicOffering;
import com.red_escuela.backend.academicstructure.api.PublicOfferingFinder;
import com.red_escuela.backend.billing.authorization.service.AuthorizationRequestExpirer;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.pricing.exception.NoEffectivePriceException;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.AddressRepository;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.pricing.OfferingReference;
import com.red_escuela.backend.shared.time.MutableClock;
import com.red_escuela.backend.testsupport.PreceptorTestFactory;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class InitialOfferingPriceApprovalIT extends AbstractIntegrationTest {
    private static final LocalDate TODAY = LocalDate.of(2027, 11, 20);
    private static final LocalDate DECEMBER_FIRST = LocalDate.of(2027, 12, 1);

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private AddressRepository addressRepository;
    @Autowired
    private PersonRepository personRepository;
    @Autowired
    private TransactionTemplate transactionTemplate;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private PriceReader priceReader;
    @Autowired
    private AuthorizationRequestExpirer expirer;
    @Autowired
    private PublicOfferingFinder publicOfferingFinder;
    @Autowired
    private PreceptorTestFactory preceptors;

    private String directorToken;
    private String administrativeToken;

    @BeforeEach
    void setUp() {
        MutableClock.INSTANCE.setDate(TODAY);
        directorToken = jwtService.generateAccessToken(person("director", "DIRECTOR"));
        administrativeToken = jwtService.generateAccessToken(person("administrative", "ADMINISTRATIVO"));
    }

    @Test
    @Tag("D-215")
    @Tag("D-218")
    void administrativeCourseWaitsForDirectorApprovalBeforeItHasAPrice() throws Exception {
        long courseId = createCourse(administrativeToken, DECEMBER_FIRST);
        OfferingReference course = OfferingReference.ofCourse(courseId);

        assertThat(versionStatusesOfCourse(courseId)).containsExactly("PROPOSED");
        assertThatThrownBy(() -> priceReader.requirePriceVersionEffectiveOn(course, FeeType.MONTHLY_INSTALLMENT, DECEMBER_FIRST))
                .isInstanceOf(NoEffectivePriceException.class);

        MutableClock.INSTANCE.setDate(LocalDate.of(2027, 11, 28));
        decide(requestIdsOfCourse(courseId).get(0), "approve", "{}").andExpect(status().isOk());

        assertThat(versionStatusesOfCourse(courseId)).containsExactly("SCHEDULED");
        assertThat(amountOn(course, FeeType.MONTHLY_INSTALLMENT, DECEMBER_FIRST)).isEqualTo(180000);
    }

    @Test
    @Tag("D-215")
    @Tag("D-272")
    void directorOfferingsArePublishedEffectiveToday() throws Exception {
        long programId = createProgram(directorToken, DECEMBER_FIRST);
        OfferingReference program = OfferingReference.ofProgram(programId);

        assertThat(requestIdsOfProgram(programId)).isEmpty();
        assertThat(amountOn(program, FeeType.MONTHLY_INSTALLMENT, TODAY)).isEqualTo(100000);
        assertThat(amountOn(program, FeeType.ENROLLMENT_FEE, TODAY)).isEqualTo(50000);
        assertThat(jdbc.queryForList("select v.direct_publication from price_version v join price p on p.id = v.price_id where p.program_id = ?",
                Boolean.class, programId)).containsOnly(true);
    }

    @Test
    @Tag("D-281")
    void administrativeProgramOpensOneRequestPerFeeAndTheyAreDecidedApart() throws Exception {
        long programId = createProgram(administrativeToken, null);
        OfferingReference program = OfferingReference.ofProgram(programId);
        List<Long> requests = requestIdsOfProgram(programId);

        assertThat(requests).hasSize(2);
        decide(requestIdOfProgramFee(programId, "MONTHLY_INSTALLMENT"), "approve", "{}").andExpect(status().isOk());
        decide(requestIdOfProgramFee(programId, "ENROLLMENT_FEE"), "reject", "{\"decisionReason\":\"revisar\"}").andExpect(status().isOk());

        assertThat(amountOn(program, FeeType.MONTHLY_INSTALLMENT, TODAY)).isEqualTo(100000);
        assertThatThrownBy(() -> priceReader.requirePriceVersionEffectiveOn(program, FeeType.ENROLLMENT_FEE, TODAY))
                .isInstanceOf(NoEffectivePriceException.class);
    }

    @Test
    @Tag("D-218")
    void undecidedInitialPriceExpiresOnItsStartDateAndCanBeProposedAgain() throws Exception {
        long courseId = createCourse(administrativeToken, DECEMBER_FIRST);

        MutableClock.INSTANCE.setDate(DECEMBER_FIRST);
        expirer.expireDueRequests();

        assertThat(versionStatusesOfCourse(courseId)).containsExactly("EXPIRED");
        long priceId = jdbc.queryForObject("select id from price where course_id = ?", Long.class, courseId);
        mockMvc.perform(post("/prices/{id}/versions", priceId).header("Authorization", "Bearer " + administrativeToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":{\"amount\":190000,\"currency\":\"ARS\"},\"effectiveFrom\":\"2027-12-10\",\"changeReason\":\"otra vez\"}"))
                .andExpect(status().isAccepted());
    }

    @Test
    @Tag("D-218")
    void pastStartDateIsRejectedAndNothingIsCreated() throws Exception {
        String name = "Curso pasado " + System.nanoTime();

        postCourse(administrativeToken, name, TODAY.minusDays(1)).andExpect(status().isBadRequest());

        assertThat(jdbc.queryForObject("select count(*) from course where name = ?", Integer.class, name)).isZero();
    }

    @Test
    @Tag("D-215")
    void editingAPendingOfferingDoesNotPublishItsPrice() throws Exception {
        long courseId = createCourse(administrativeToken, null);

        mockMvc.perform(put("/courses/{id}", courseId).header("Authorization", "Bearer " + administrativeToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"price\":{\"amount\":200000,\"currency\":\"ARS\"}}"))
                .andExpect(status().isConflict());

        assertThat(versionStatusesOfCourse(courseId)).containsExactly("PROPOSED");
    }

    @Test
    @Tag("D-214")
    @Tag("D-095")
    void administrativeChangeOfACurrentCoursePriceWaitsForTheDirector() throws Exception {
        long courseId = createCourse(directorToken, null);
        OfferingReference course = OfferingReference.ofCourse(courseId);

        updateCoursePrice(administrativeToken, courseId, 200000).andExpect(status().isOk());

        assertThat(requestIdsOfCourse(courseId)).hasSize(1);
        assertThat(amountOn(course, FeeType.MONTHLY_INSTALLMENT, TODAY)).isEqualTo(180000);

        decide(requestIdsOfCourse(courseId).get(0), "approve", "{}").andExpect(status().isOk());

        assertThat(amountOn(course, FeeType.MONTHLY_INSTALLMENT, TODAY)).isEqualTo(200000);
    }

    @Test
    @Tag("D-110")
    @Tag("D-277")
    void directorMayApproveAChangeProposedWhileTheirOwnVersionOfThatDayAwaitsTheJob() throws Exception {
        long programId = createProgram(directorToken, null);
        OfferingReference program = OfferingReference.ofProgram(programId);
        long priceId = jdbc.queryForObject("select id from price where program_id = ? and fee_type = 'MONTHLY_INSTALLMENT'", Long.class, programId);
        mockMvc.perform(post("/prices/{priceId}/versions", priceId).header("Authorization", "Bearer " + directorToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":{\"amount\":150000,\"currency\":\"ARS\"},\"effectiveFrom\":\"" + TODAY.plusDays(1) + "\",\"changeReason\":\"motivo\"}"))
                .andExpect(status().isCreated());
        MutableClock.INSTANCE.setDate(TODAY.plusDays(1));

        mockMvc.perform(put("/programs/{id}", programId).header("Authorization", "Bearer " + administrativeToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"price\":{\"amount\":170000,\"currency\":\"ARS\"}}"))
                .andExpect(status().isOk());

        assertThat(amountOn(program, FeeType.MONTHLY_INSTALLMENT, TODAY.plusDays(1))).isEqualTo(150000);
        decide(requestIdOfProgramFee(programId, "MONTHLY_INSTALLMENT"), "approve", "{}").andExpect(status().isOk());
        assertThat(amountOn(program, FeeType.MONTHLY_INSTALLMENT, TODAY.plusDays(1))).isEqualTo(170000);
    }

    @Test
    @Tag("D-214")
    @Tag("D-281")
    void administrativeChangeOfCurrentProgramPricesOpensOneScheduledRequestPerFee() throws Exception {
        long programId = createProgram(directorToken, null);
        OfferingReference program = OfferingReference.ofProgram(programId);

        mockMvc.perform(put("/programs/{id}", programId).header("Authorization", "Bearer " + administrativeToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"price\":{\"amount\":120000,\"currency\":\"ARS\"},\"enrollmentFeeAmount\":{\"amount\":60000,\"currency\":\"ARS\"}"
                                + startField(DECEMBER_FIRST) + "}"))
                .andExpect(status().isOk());

        assertThat(requestIdsOfProgram(programId)).hasSize(2);
        decide(requestIdOfProgramFee(programId, "MONTHLY_INSTALLMENT"), "approve", "{}").andExpect(status().isOk());

        assertThat(amountOn(program, FeeType.MONTHLY_INSTALLMENT, TODAY)).isEqualTo(100000);
        assertThat(amountOn(program, FeeType.MONTHLY_INSTALLMENT, DECEMBER_FIRST)).isEqualTo(120000);
        assertThat(amountOn(program, FeeType.ENROLLMENT_FEE, DECEMBER_FIRST)).isEqualTo(50000);
    }

    @Test
    @Tag("D-214")
    void directorAndViceDirectorChangeACurrentPriceDirectly() throws Exception {
        String viceDirectorToken = jwtService.generateAccessToken(person("vicedirector", "SUBDIRECTOR"));
        long courseId = createCourse(directorToken, null);
        OfferingReference course = OfferingReference.ofCourse(courseId);

        updateCoursePrice(directorToken, courseId, 200000).andExpect(status().isOk());
        assertThat(amountOn(course, FeeType.MONTHLY_INSTALLMENT, TODAY)).isEqualTo(200000);

        updateCoursePrice(viceDirectorToken, courseId, 210000).andExpect(status().isOk());
        assertThat(amountOn(course, FeeType.MONTHLY_INSTALLMENT, TODAY)).isEqualTo(210000);
        assertThat(requestIdsOfCourse(courseId)).isEmpty();
    }

    @Test
    @Tag("D-275")
    void offeringsAppearInTheCatalogOnlyOnceEveryFeeIsEffective() throws Exception {
        long programId = createProgram(administrativeToken, null);
        long courseId = createCourse(administrativeToken, null);
        jdbc.update("update program set visible_in_catalog = true where id = ?", programId);
        jdbc.update("update course set visible_in_catalog = true where id = ?", courseId);

        assertThat(publishedProgramIds()).doesNotContain(programId);
        assertThat(publishedCourseIds()).doesNotContain(courseId);
        assertThat(catalogIds("/programs")).doesNotContain(programId);
        assertThat(catalogIds("/courses")).doesNotContain(courseId);

        decide(requestIdOfProgramFee(programId, "MONTHLY_INSTALLMENT"), "approve", "{}").andExpect(status().isOk());
        assertThat(publishedProgramIds()).doesNotContain(programId);
        decide(requestIdOfProgramFee(programId, "ENROLLMENT_FEE"), "approve", "{}").andExpect(status().isOk());
        decide(requestIdsOfCourse(courseId).get(0), "approve", "{}").andExpect(status().isOk());

        assertThat(publishedProgramIds()).contains(programId);
        assertThat(publishedCourseIds()).contains(courseId);
        assertThat(catalogIds("/programs")).contains(programId);
        assertThat(catalogIds("/courses")).contains(courseId);
    }

    @Test
    @Tag("D-218")
    void priceStatusFollowsTheProposalAndARejectedPriceIsProposedAgainFromTheChosenDate() throws Exception {
        long courseId = createCourse(administrativeToken, DECEMBER_FIRST);

        priceStatus(courseId, administrativeToken)
                .andExpect(jsonPath("$.approvalRequired").value(true))
                .andExpect(jsonPath("$.tuition.status").value("PENDING_APPROVAL"))
                .andExpect(jsonPath("$.tuition.effectiveFrom").value("2027-12-01"));

        decide(requestIdsOfCourse(courseId).get(0), "reject", "{\"decisionReason\":\"revisar\"}").andExpect(status().isOk());
        priceStatus(courseId, administrativeToken)
                .andExpect(jsonPath("$.tuition.status").value("REJECTED"))
                .andExpect(jsonPath("$.tuition.rejectionReason").value("revisar"));

        mockMvc.perform(put("/courses/{id}", courseId).header("Authorization", "Bearer " + administrativeToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"price\":{\"amount\":190000,\"currency\":\"ARS\"},\"priceEffectiveFrom\":\"2027-12-10\"}"))
                .andExpect(status().isOk());

        priceStatus(courseId, administrativeToken)
                .andExpect(jsonPath("$.tuition.status").value("PENDING_APPROVAL"))
                .andExpect(jsonPath("$.tuition.effectiveFrom").value("2027-12-10"));
    }

    @Test
    @Tag("D-218")
    void expiredAndApprovedButNotYetStartedPricesAreReportedUntilAPriceRules() throws Exception {
        long expiredCourseId = createCourse(administrativeToken, DECEMBER_FIRST);
        long approvedCourseId = createCourse(administrativeToken, LocalDate.of(2027, 12, 15));
        decide(requestIdsOfCourse(approvedCourseId).get(0), "approve", "{}").andExpect(status().isOk());

        MutableClock.INSTANCE.setDate(DECEMBER_FIRST);
        expirer.expireDueRequests();

        priceStatus(expiredCourseId, administrativeToken).andExpect(jsonPath("$.tuition.status").value("EXPIRED"));
        priceStatus(approvedCourseId, administrativeToken).andExpect(jsonPath("$.tuition.status").value("SCHEDULED"));

        long publishedCourseId = createCourse(directorToken, null);
        priceStatus(publishedCourseId, directorToken)
                .andExpect(jsonPath("$.approvalRequired").value(false))
                .andExpect(jsonPath("$.tuition").doesNotExist());
    }

    private ResultActions priceStatus(long courseId, String token) throws Exception {
        return mockMvc.perform(get("/courses/{id}/price-status", courseId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    private List<Long> publishedProgramIds() {
        return publicOfferingFinder.findPublishedPrograms().stream().map(PublicOffering::id).toList();
    }

    private List<Long> publishedCourseIds() {
        return publicOfferingFinder.findPublishedCourses().stream().map(PublicOffering::id).toList();
    }

    private List<Long> catalogIds(String path) throws Exception {
        String response = mockMvc.perform(get(path + "?status=ACTIVE&visibleInCatalog=true").header("Authorization", "Bearer " + administrativeToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).valueStream().map(node -> node.get("id").asLong()).toList();
    }

    private ResultActions updateCoursePrice(String token, long courseId, int amount) throws Exception {
        return mockMvc.perform(put("/courses/{id}", courseId).header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"price\":{\"amount\":" + amount + ",\"currency\":\"ARS\"}}"));
    }

    private long createProgram(String token, LocalDate start) throws Exception {
        String body = "{\"name\":\"Carrera inicial " + System.nanoTime() + "\",\"totalYears\":3,\"totalCreditsRequired\":100,"
                + "\"price\":{\"amount\":100000,\"currency\":\"ARS\"},\"enrollmentFeeAmount\":{\"amount\":50000,\"currency\":\"ARS\"}" + startField(start) + "}";
        String response = mockMvc.perform(post("/programs").header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private long createCourse(String token, LocalDate start) throws Exception {
        String response = postCourse(token, "Curso inicial " + System.nanoTime(), start)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private ResultActions postCourse(String token, String name, LocalDate start) throws Exception {
        long termId = transactionTemplate.execute(status -> new CycleTestFixtures(entityManager).term(2027).getId());
        Map<String, Object> body = new java.util.HashMap<>(Map.of("name", name, "termId", termId, "capacity", 10, "durationMonths", 6,
                "price", Map.of("amount", 180000, "currency", "ARS"), "responsiblePreceptorIds", List.of(preceptors.createPreceptorId())));
        if (start != null) {
            body.put("priceEffectiveFrom", start.toString());
        }
        return mockMvc.perform(post("/courses").header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    private static String startField(LocalDate start) {
        return start == null ? "" : ",\"priceEffectiveFrom\":\"" + start + "\"";
    }

    private ResultActions decide(long requestId, String action, String body) throws Exception {
        return mockMvc.perform(post("/authorization-requests/{id}/" + action, requestId).header("Authorization", "Bearer " + directorToken)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private List<Long> requestIdsOfProgram(long programId) {
        return jdbc.queryForList("select v.authorization_request_id from price_version v join price p on p.id = v.price_id "
                + "where p.program_id = ? and v.authorization_request_id is not null", Long.class, programId);
    }

    private long requestIdOfProgramFee(long programId, String feeType) {
        return jdbc.queryForObject("select v.authorization_request_id from price_version v join price p on p.id = v.price_id "
                + "where p.program_id = ? and p.fee_type = ? and v.authorization_request_id is not null", Long.class, programId, feeType);
    }

    private List<Long> requestIdsOfCourse(long courseId) {
        return jdbc.queryForList("select v.authorization_request_id from price_version v join price p on p.id = v.price_id where p.course_id = ? and v.authorization_request_id is not null",
                Long.class, courseId);
    }

    private List<String> versionStatusesOfCourse(long courseId) {
        return jdbc.queryForList("select v.status from price_version v join price p on p.id = v.price_id where p.course_id = ? order by v.id",
                String.class, courseId);
    }

    private long amountOn(OfferingReference offering, FeeType feeType, LocalDate date) {
        return priceReader.requirePriceVersionEffectiveOn(offering, feeType, date).finalAmount().value().amount().longValue();
    }

    private Person person(String prefix, String roleName) {
        return transactionTemplate.execute(status -> {
            String username = prefix + "." + System.nanoTime();
            Person person = new Person();
            person.setUsername(username);
            person.setDni(Long.toString(Math.abs((long) username.hashCode())));
            person.setName("Persona");
            person.setLastname("Prueba");
            person.setEmail(username + "@example.com");
            person.setAddress(addressRepository.save(new com.red_escuela.backend.shared.domain.Address()));
            person.setStatus(StatusType.ACTIVE);
            person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
            return personRepository.save(person);
        });
    }
}
