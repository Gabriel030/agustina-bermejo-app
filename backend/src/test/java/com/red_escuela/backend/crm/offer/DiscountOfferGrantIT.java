package com.red_escuela.backend.crm.offer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.repository.ProgramRepository;
import com.red_escuela.backend.billing.collections.service.AbstractOverdueContactIT;
import com.red_escuela.backend.crm.offer.usecase.ExpireDiscountOffersUseCase;
import com.red_escuela.backend.enrollment.events.ProgramApplicationApprovedEvent;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.module.DiscountBudgetCategory;
import com.red_escuela.backend.shared.module.DiscountCatalogItem;
import com.red_escuela.backend.shared.module.DiscountCatalogPort;
import com.red_escuela.backend.shared.module.DiscountCostEstimate;
import com.red_escuela.backend.shared.module.DiscountCostQuery;
import com.red_escuela.backend.enrollment.events.ProgramEnrollmentWithdrawnEvent;
import com.red_escuela.backend.shared.module.DiscountOfferKind;
import com.red_escuela.backend.shared.module.DiscountGrantOutcome;
import com.red_escuela.backend.shared.module.DiscountGrantPort;
import com.red_escuela.backend.shared.module.DiscountGrantRequest;
import com.red_escuela.backend.shared.time.MutableClock;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@ActiveProfiles("test")
class DiscountOfferGrantIT extends AbstractOverdueContactIT {

    private static final long GRANTABLE_DEFINITION = 7101L;
    private static final long PROGRAM_ENROLLMENT_ID = 4242L;

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private ExpireDiscountOffersUseCase expireDiscountOffers;
    @Autowired private ApplicationEventPublisher eventPublisher;
    @Autowired private ProgramRepository programRepository;
    @Autowired private DiscountCatalogPort catalogPort;
    @Autowired private DiscountGrantPort grantPort;

    private final List<DiscountGrantRequest> grantRequests = new ArrayList<>();
    private String director;
    private String administrative;
    private Person administrativePerson;
    private Program program;
    private long budgetId;

    @BeforeEach
    void setUpOffersAndPorts() throws Exception {
        cleanOffers();
        grantRequests.clear();
        MutableClock.INSTANCE.setDateTime(LocalDateTime.of(LocalDate.of(2027, 5, 10), LocalTime.of(10, 0)));
        director = tokenOf(newPerson("director", "DIRECTOR"));
        administrativePerson = newPerson("administrativo", "ADMINISTRATIVO");
        administrative = tokenOf(administrativePerson);
        DiscountCatalogItem grantable = new DiscountCatalogItem(GRANTABLE_DEFINITION, "Beca parcial", DiscountBudgetCategory.INSTALLMENTS,
                Optional.empty(), Optional.empty(), Optional.of(DiscountOfferKind.SCHOLARSHIP));
        doReturn(List.of(grantable)).when(catalogPort).listAvailable(DiscountBudgetCategory.INSTALLMENTS);
        doAnswer(call -> DiscountCostEstimate.estimated(Money.of(BigDecimal.valueOf(100L * call.<DiscountCostQuery>getArgument(0).coveredInstallments()), Currency.ARS)))
                .when(catalogPort).estimateCost(any());
        program = programOf("Carrera ofertada");
        budgetId = createBudget();
    }

    @AfterEach
    void cleanOffers() {
        jdbc.update("delete from discount_offer_enrollment_reservation");
        jdbc.update("delete from discount_offer");
        jdbc.update("delete from discount_budget_entry");
        jdbc.update("delete from discount_budget");
        jdbc.update("delete from person_follow_up_task where description like 'No se pudo otorgar el descuento%'");
    }

    private void grantPortAnswers(DiscountGrantOutcome outcome) {
        doAnswer(call -> {
            grantRequests.add(call.getArgument(0));
            return outcome;
        }).when(grantPort).grant(any());
    }

    private String tokenOf(Person person) {
        return "Bearer " + jwtService.generateAccessToken(person);
    }

    private Program programOf(String name) {
        Program created = new Program();
        created.setName(name + " " + System.nanoTime());
        created.setTotalYears(1);
        created.setTotalCreditsRequired(10);
        return programRepository.save(created);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String token, String body) throws Exception {
        request.header("Authorization", token);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(request);
    }

    private long createBudget() throws Exception {
        return createBudget(LocalDate.now(MutableClock.INSTANCE).getYear(), "1000.00");
    }

    private long createBudget(int year, String limit) throws Exception {
        String response = send(post("/discount-budgets"), director, "{\"line\":\"SCHOLARSHIPS\",\"year\":" + year
                + ",\"limit\":{\"amount\":\"" + limit + "\",\"currency\":\"ARS\"}}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private Student approvedOfferStudent(Program offeredProgram) throws Exception {
        Student prospect = newStudent();
        jdbc.update("update student set onboarding_status = 'PROSPECTO' where id = ?", prospect.getId());
        String body = "{\"studentId\":" + prospect.getId() + ",\"category\":\"SCHOLARSHIP_INSTALLMENTS\",\"discountDefinitionId\":"
                + GRANTABLE_DEFINITION + ",\"programId\":" + offeredProgram.getId() + ",\"terms\":{\"percent\":50},\"coveredInstallments\":4}";
        String response = send(post("/discount-offers"), administrative, body).andExpect(status().isCreated()).andReturn().getResponse()
                .getContentAsString();
        long offerId = objectMapper.readTree(response).get("id").asLong();
        long version = objectMapper.readTree(response).get("version").asLong();
        send(post("/discount-offers/" + offerId + "/approve"), director, "{\"version\":" + version + ",\"reason\":\"Motivo de prueba\"}")
                .andExpect(status().isOk());
        return prospect;
    }

    private void publishApproval(Student student, Program enrolledProgram, Long programEnrollmentId) {
        eventPublisher.publishEvent(ProgramApplicationApprovedEvent.approvedFor(1L, student.getPerson().getId(), enrolledProgram.getName(),
                enrolledProgram.getId(), programEnrollmentId));
    }

    private Map<String, Object> offerRow(Student student) {
        return jdbc.queryForMap("select * from discount_offer where student_id = ?", student.getId());
    }

    private BigDecimal ledgerTotal(String type) {
        return ledgerTotal(budgetId, type);
    }

    private BigDecimal ledgerTotal(long ofBudgetId, String type) {
        return jdbc.queryForObject("select coalesce(sum(amount), 0) from discount_budget_entry where budget_id = ? and type = ?",
                BigDecimal.class, ofBudgetId, type);
    }

    private BigDecimal netReserved(long ofBudgetId) {
        return ledgerTotal(ofBudgetId, "RESERVATION").subtract(ledgerTotal(ofBudgetId, "RELEASE"));
    }

    private Map<String, Object> enrollmentReservationRow() {
        return jdbc.queryForMap("select * from discount_offer_enrollment_reservation where program_enrollment_id = ?", PROGRAM_ENROLLMENT_ID);
    }

    private int failureTasks(Student student) {
        return jdbc.queryForObject("select count(*) from person_follow_up_task where person_id = ? and context = 'ADMISSION' and assignee_person_id = ?"
                + " and description like 'No se pudo otorgar el descuento%'", Integer.class, student.getPerson().getId(), administrativePerson.getId());
    }

    @Test
    void approvedOfferIsGrantedOnEnrollmentAndItsReservationMovesToTheEnrollment() throws Exception {
        grantPortAnswers(new DiscountGrantOutcome.Granted(555L));
        Student student = approvedOfferStudent(program);

        publishApproval(student, program, PROGRAM_ENROLLMENT_ID);

        Map<String, Object> offer = offerRow(student);
        assertThat(offer.get("status")).isEqualTo("GRANTED");
        assertThat(offer.get("student_discount_id")).isEqualTo(555L);
        assertThat(offer.get("closed_at")).isNotNull();
        assertThat(ledgerTotal("CONSUMPTION")).isEqualByComparingTo("0.00");
        assertThat(ledgerTotal("RELEASE")).isEqualByComparingTo("400.00");
        assertThat(netReserved(budgetId)).isEqualByComparingTo("400.00");
        assertThat(enrollmentReservationRow().get("amount")).isEqualTo(new BigDecimal("400.00"));
        assertThat(grantRequests).hasSize(1);
        DiscountGrantRequest request = grantRequests.get(0);
        assertThat(request.enrollmentId()).isEqualTo(PROGRAM_ENROLLMENT_ID);
        assertThat(request.discountDefinitionId()).isEqualTo(GRANTABLE_DEFINITION);
        assertThat(request.coveredInstallments()).contains(4);
        assertThat(request.terms()).isPresent();
    }

    @Test
    void theSameEventPublishedTwiceGrantsOnlyOnce() throws Exception {
        grantPortAnswers(new DiscountGrantOutcome.Granted(555L));
        Student student = approvedOfferStudent(program);

        publishApproval(student, program, PROGRAM_ENROLLMENT_ID);
        publishApproval(student, program, PROGRAM_ENROLLMENT_ID);

        assertThat(grantRequests).hasSize(1);
        assertThat(netReserved(budgetId)).isEqualByComparingTo("400.00");
    }

    @Test
    void anAlreadyGrantedDiscountClosesTheOfferAsGranted() throws Exception {
        grantPortAnswers(new DiscountGrantOutcome.AlreadyGranted(556L));
        Student student = approvedOfferStudent(program);

        publishApproval(student, program, PROGRAM_ENROLLMENT_ID);

        assertThat(offerRow(student).get("status")).isEqualTo("GRANTED");
        assertThat(offerRow(student).get("student_discount_id")).isEqualTo(556L);
        assertThat(netReserved(budgetId)).isEqualByComparingTo("400.00");
    }

    @Test
    void aBillingRejectionLeavesTheOfferFailedKeepsTheReservationAndCreatesAnAdmissionTask() throws Exception {
        grantPortAnswers(new DiscountGrantOutcome.Rejected("SCHOLARSHIP_NOT_AVAILABLE_WITH_ANNUAL_UPFRONT", "Rige el pago anual."));
        Student student = approvedOfferStudent(program);

        publishApproval(student, program, PROGRAM_ENROLLMENT_ID);

        Map<String, Object> offer = offerRow(student);
        assertThat(offer.get("status")).isEqualTo("GRANT_FAILED");
        assertThat(offer.get("grant_failure_code")).isEqualTo("SCHOLARSHIP_NOT_AVAILABLE_WITH_ANNUAL_UPFRONT");
        assertThat(offer.get("grant_failure_message")).isEqualTo("Rige el pago anual.");
        assertThat(ledgerTotal("CONSUMPTION")).isEqualByComparingTo("0.00");
        assertThat(ledgerTotal("RELEASE")).isEqualByComparingTo("0.00");
        assertThat(failureTasks(student)).isEqualTo(1);
        send(get("/discount-offers/" + offer.get("id")), director, null).andExpect(jsonPath("$.status").value("GRANT_FAILED"))
                .andExpect(jsonPath("$.grantFailureMessage").value("Rige el pago anual."));
    }

    @Test
    void aFailedOfferIsNotRetriedNorExpiredAndItsReservationStaysHeld() throws Exception {
        grantPortAnswers(new DiscountGrantOutcome.Rejected("DISCOUNT_NOT_GRANTABLE", "Este tipo de descuento no se otorga por este circuito."));
        Student student = approvedOfferStudent(program);
        publishApproval(student, program, PROGRAM_ENROLLMENT_ID);

        publishApproval(student, program, PROGRAM_ENROLLMENT_ID);
        MutableClock.INSTANCE.advance(Duration.ofDays(60));
        expireDiscountOffers.expireDiscountOffers();

        assertThat(grantRequests).hasSize(1);
        assertThat(failureTasks(student)).isEqualTo(1);
        assertThat(offerRow(student).get("status")).isEqualTo("GRANT_FAILED");
        assertThat(ledgerTotal("RELEASE")).isEqualByComparingTo("0.00");
    }

    @Test
    void aGrantAwaitingAuthorizationKeepsTheRequestIdAndIsNeverRetried() throws Exception {
        grantPortAnswers(new DiscountGrantOutcome.AwaitingAuthorization(88L));
        Student student = approvedOfferStudent(program);

        publishApproval(student, program, PROGRAM_ENROLLMENT_ID);
        publishApproval(student, program, PROGRAM_ENROLLMENT_ID);

        Map<String, Object> offer = offerRow(student);
        assertThat(offer.get("status")).isEqualTo("AWAITING_AUTHORIZATION");
        assertThat(offer.get("authorization_request_id")).isEqualTo(88L);
        assertThat(grantRequests).hasSize(1);
        assertThat(ledgerTotal("CONSUMPTION")).isEqualByComparingTo("0.00");
    }

    @Test
    void enrollingInAnotherProgramGrantsNothingAndTheOfferStaysApproved() throws Exception {
        grantPortAnswers(new DiscountGrantOutcome.Granted(555L));
        Student student = approvedOfferStudent(program);
        Program otherProgram = programOf("Otra carrera");

        publishApproval(student, otherProgram, PROGRAM_ENROLLMENT_ID);

        assertThat(grantRequests).isEmpty();
        assertThat(offerRow(student).get("status")).isEqualTo("APPROVED");
        assertThat(ledgerTotal("CONSUMPTION")).isEqualByComparingTo("0.00");
    }

    @Test
    void anApprovalWithoutEnrollmentYetGrantsNothing() throws Exception {
        grantPortAnswers(new DiscountGrantOutcome.Granted(555L));
        Student student = approvedOfferStudent(program);

        publishApproval(student, program, null);

        assertThat(grantRequests).isEmpty();
        assertThat(offerRow(student).get("status")).isEqualTo("APPROVED");
    }

    @Test
    void anOfferOfAnotherPersonIsNotGranted() throws Exception {
        grantPortAnswers(new DiscountGrantOutcome.Granted(555L));
        Student offered = approvedOfferStudent(program);
        Student other = newStudent();

        publishApproval(other, program, PROGRAM_ENROLLMENT_ID);

        assertThat(grantRequests).isEmpty();
        assertThat(offerRow(offered).get("status")).isEqualTo("APPROVED");
    }

    @Test
    void enrollmentApprovalReservesOnlyTheInstallmentsOfTheCurrentYear() throws Exception {
        grantPortAnswers(new DiscountGrantOutcome.Granted(555L));
        MutableClock.INSTANCE.setDateTime(LocalDateTime.of(LocalDate.of(2027, 11, 10), LocalTime.of(10, 0)));
        Student student = approvedOfferStudent(program);

        publishApproval(student, program, PROGRAM_ENROLLMENT_ID);

        assertThat(netReserved(budgetId)).isEqualByComparingTo("200.00");
        assertThat(enrollmentReservationRow().get("amount")).isEqualTo(new BigDecimal("200.00"));
    }

    @Test
    void droppingTheEnrollmentReleasesItsReservationAndTheBudgetGoesBackToTheLimit() throws Exception {
        grantPortAnswers(new DiscountGrantOutcome.Granted(555L));
        Student student = approvedOfferStudent(program);
        publishApproval(student, program, PROGRAM_ENROLLMENT_ID);

        eventPublisher.publishEvent(ProgramEnrollmentWithdrawnEvent.withdrawn(student.getId(), PROGRAM_ENROLLMENT_ID));

        assertThat(netReserved(budgetId)).isEqualByComparingTo("0.00");
        assertThat(enrollmentReservationRow().get("released_at")).isNotNull();
    }

    @Test
    void droppingTheSameEnrollmentTwiceReleasesOnce() throws Exception {
        grantPortAnswers(new DiscountGrantOutcome.Granted(555L));
        Student student = approvedOfferStudent(program);
        publishApproval(student, program, PROGRAM_ENROLLMENT_ID);

        eventPublisher.publishEvent(ProgramEnrollmentWithdrawnEvent.withdrawn(student.getId(), PROGRAM_ENROLLMENT_ID));
        eventPublisher.publishEvent(ProgramEnrollmentWithdrawnEvent.withdrawn(student.getId(), PROGRAM_ENROLLMENT_ID));

        assertThat(netReserved(budgetId)).isEqualByComparingTo("0.00");
    }

    @Test
    void droppingAnEnrollmentWithoutReservationsChangesNothing() throws Exception {
        Student student = newStudent();

        eventPublisher.publishEvent(ProgramEnrollmentWithdrawnEvent.withdrawn(student.getId(), PROGRAM_ENROLLMENT_ID));

        assertThat(netReserved(budgetId)).isEqualByComparingTo("0.00");
    }

    @Test
    void enrollmentInANewAcademicYearReservesAgainstTheNewYearLimitWithoutCarryingTheOldBalance() throws Exception {
        grantPortAnswers(new DiscountGrantOutcome.Granted(555L));
        MutableClock.INSTANCE.setDateTime(LocalDateTime.of(LocalDate.of(2027, 12, 20), LocalTime.of(10, 0)));
        Student student = approvedOfferStudent(program);
        long newYearBudgetId = createBudget(2028, "1000.00");
        MutableClock.INSTANCE.setDateTime(LocalDateTime.of(LocalDate.of(2028, 1, 5), LocalTime.of(10, 0)));

        publishApproval(student, program, PROGRAM_ENROLLMENT_ID);

        assertThat(netReserved(budgetId)).isEqualByComparingTo("0.00");
        assertThat(netReserved(newYearBudgetId)).isEqualByComparingTo("400.00");
        assertThat(enrollmentReservationRow().get("budget_id")).isEqualTo(newYearBudgetId);
    }

    @Test
    void aNewYearLimitThatDoesNotCoverTheCostFailsTheGrantAndKeepsTheOfferHold() throws Exception {
        grantPortAnswers(new DiscountGrantOutcome.Granted(555L));
        MutableClock.INSTANCE.setDateTime(LocalDateTime.of(LocalDate.of(2027, 12, 20), LocalTime.of(10, 0)));
        Student student = approvedOfferStudent(program);
        long newYearBudgetId = createBudget(2028, "100.00");
        MutableClock.INSTANCE.setDateTime(LocalDateTime.of(LocalDate.of(2028, 1, 5), LocalTime.of(10, 0)));

        publishApproval(student, program, PROGRAM_ENROLLMENT_ID);

        Map<String, Object> offer = offerRow(student);
        assertThat(offer.get("status")).isEqualTo("GRANT_FAILED");
        assertThat(offer.get("grant_failure_code")).isEqualTo("DISCOUNT_BUDGET_CEILING_REACHED");
        assertThat(grantRequests).isEmpty();
        assertThat(netReserved(budgetId)).isEqualByComparingTo("400.00");
        assertThat(netReserved(newYearBudgetId)).isEqualByComparingTo("0.00");
    }
}
