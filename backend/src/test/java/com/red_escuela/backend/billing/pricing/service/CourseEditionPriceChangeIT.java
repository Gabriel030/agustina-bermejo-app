package com.red_escuela.backend.billing.pricing.service;

import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.CourseEditionPeriod;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.billing.authorization.domain.AuthorizationResumeOutcome;
import com.red_escuela.backend.billing.authorization.repository.AuthorizationRequestRepository;
import com.red_escuela.backend.billing.authorization.service.AuthorizationRequestExpirer;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.support.PriceFixtures;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.AddressRepository;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.pricing.OfferingReference;
import com.red_escuela.backend.shared.time.MutableClock;
import com.red_escuela.backend.testsupport.CourseEditionFixtures;
import com.red_escuela.backend.testsupport.TermFixtures;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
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
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class CourseEditionPriceChangeIT extends AbstractIntegrationTest {
    private static final LocalDate TODAY = LocalDate.of(2027, 8, 20);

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
    private JdbcTemplate jdbc;
    @Autowired
    private EntityManager entityManager;

    private Person director;
    private String directorToken;
    private String administrativeToken;
    private long courseId;
    private long upcoming;
    private long second;
    private long started;

    @BeforeEach
    void setUp() {
        MutableClock.INSTANCE.setDate(TODAY);
        director = person("director", "DIRECTOR");
        directorToken = jwtService.generateAccessToken(director);
        administrativeToken = jwtService.generateAccessToken(person("administrative", "ADMINISTRATIVO"));
        transactionTemplate.executeWithoutResult(tx -> {
            Term term = TermFixtures.newTerm();
            term.setYear(2027);
            term.setStatus(StatusType.ACTIVE);
            entityManager.persist(term);
            Course course = new Course();
            course.setName("Curso " + System.nanoTime());
            course.setTerm(term);
            course.setDurationMonths(6);
            course.setIsActive(StatusType.ACTIVE);
            entityManager.persist(course);
            courseId = course.getId();
            PriceFixtures.persistPriceVersion(null, courseId, FeeType.MONTHLY_INSTALLMENT, "Cuota", ars(1000), TODAY.minusMonths(3), director.getId());
            upcoming = edition(course, term, TODAY.plusMonths(1));
            second = edition(course, term, TODAY.plusMonths(2));
            started = edition(course, term, TODAY);
        });
    }

    @Test
    void directorRaisesChosenEditionsByPercentageAndStartedOnesAreRefused() throws Exception {
        change(directorToken, "\"increasePercent\":8", upcoming, started).andExpect(status().isConflict());
        assertThat(ownAmountOf(upcoming)).isNull();

        change(directorToken, "\"increasePercent\":8", upcoming, second).andExpect(status().isCreated());

        assertThat(ownAmountOf(upcoming)).isEqualByComparingTo("1080");
        assertThat(ownAmountOf(second)).isEqualByComparingTo("1080");
        assertThat(ownAmountOf(started)).isNull();
        assertThat(jdbc.queryForObject("select v.decided_by_id from price_version v join price p on p.id = v.price_id where p.academic_offering_cycle_id = ?",
                Long.class, upcoming)).isEqualTo(director.getId());
    }

    @Test
    void changeWithoutAuthorityStaysPendingBlocksAnotherOneAndIsAppliedOnApprovalDaysLater() throws Exception {
        long requestId = pendingChange(1200, upcoming, second);

        assertThat(statusesOf(requestId)).containsExactly("PROPOSED", "PROPOSED");
        change(directorToken, amount(1300), upcoming).andExpect(status().isConflict());
        change(administrativeToken, amount(1300), second).andExpect(status().isConflict());

        MutableClock.INSTANCE.setDate(TODAY.plusDays(2));
        decide(requestId, "approve", "{}").andExpect(status().isOk());

        assertThat(statusesOf(requestId)).containsExactly("EFFECTIVE", "EFFECTIVE");
        assertThat(ownAmountOf(second)).isEqualByComparingTo("1200");
    }

    @Test
    void rejectingThePendingChangeRejectsEveryEdition() throws Exception {
        long requestId = pendingChange(1200, upcoming, second);

        decide(requestId, "reject", "{\"reason\":\"no corresponde\"}").andExpect(status().isOk());

        assertThat(statusesOf(requestId)).containsExactly("REJECTED", "REJECTED");
        change(directorToken, amount(1300), upcoming).andExpect(status().isCreated());
    }

    @Test
    void approvalAfterAnEditionStartedRejectsTheWholeChange() throws Exception {
        long requestId = pendingChange(1200, upcoming, second);
        MutableClock.INSTANCE.setDate(TODAY.plusMonths(1));

        decide(requestId, "approve", "{}");

        assertThat(statusesOf(requestId)).doesNotContain("EFFECTIVE", "SCHEDULED");
    }

    @Test
    void editionWithOwnPriceCannotBeDeleted() throws Exception {
        change(directorToken, amount(1200), upcoming).andExpect(status().isCreated());
        jdbc.update("update academic_offering_cycle set status = 'DRAFT' where id = ?", upcoming);

        mockMvc.perform(delete("/academic-offering-cycles/{id}", upcoming).header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("La comisión tiene precio propio con historial y no se puede borrar."));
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

    private long edition(Course course, Term term, LocalDate start) {
        AcademicOfferingCycle cycle = CourseEditionFixtures.newEdition(course, term, AcademicOfferingCycleStatus.APPROVED,
                entityManager.getReference(Person.class, director.getId()));
        cycle.setCoursePeriod(new CourseEditionPeriod(start, null, null, null));
        entityManager.persist(cycle);
        return cycle.getId();
    }

    private static Money ars(long amount) {
        return Money.of(BigDecimal.valueOf(amount), Currency.ARS);
    }

    private static String amount(long value) {
        return "\"amount\":{\"amount\":" + value + ",\"currency\":\"ARS\"}";
    }

    private ResultActions change(String token, String adjustment, Long... editionIds) throws Exception {
        return mockMvc.perform(post("/courses/{id}/edition-prices/changes", courseId).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"editionIds\":" + Arrays.toString(editionIds) + "," + adjustment + ",\"changeReason\":\"aumento\"}"));
    }

    private long pendingChange(long value, Long... editionIds) throws Exception {
        String response = change(administrativeToken, amount(value), editionIds).andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("authorizationRequestId").asLong();
    }

    private ResultActions decide(long requestId, String action, String json) throws Exception {
        return mockMvc.perform(post("/authorization-requests/{id}/" + action, requestId).header("Authorization", "Bearer " + directorToken)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private List<String> statusesOf(long requestId) {
        return jdbc.queryForList("select status from price_version where authorization_request_id = ? order by id", String.class, requestId);
    }

    private BigDecimal ownAmountOf(long editionId) {
        List<BigDecimal> found = jdbc.queryForList("select v.amount from price_version v join price p on p.id = v.price_id "
                + "where p.academic_offering_cycle_id = ? and v.status = 'EFFECTIVE'", BigDecimal.class, editionId);
        return found.isEmpty() ? null : found.getFirst();
    }
}
