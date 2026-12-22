package com.red_escuela.backend.billing.discount.service;

import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.billing.discount.DiscountDraftBuilder;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinition;
import com.red_escuela.backend.billing.discount.domain.StudentDiscount;
import com.red_escuela.backend.billing.discount.domain.StudentDiscountOrigin;
import com.red_escuela.backend.billing.discount.domain.StudentDiscountStatus;
import com.red_escuela.backend.billing.discount.operation.CreateDiscountDefinitionCommand;
import com.red_escuela.backend.billing.discount.operation.CreateDiscountDefinitionOperation;
import com.red_escuela.backend.billing.discount.repository.StudentDiscountRepository;
import com.red_escuela.backend.billing.invoice.operation.IssuingScenarioFactory;
import com.red_escuela.backend.billing.operation.BillingOperationOutcome;
import com.red_escuela.backend.billing.operation.BillingOperationPipeline;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.repository.AddressRepository;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.module.DiscountBudgetCategory;
import com.red_escuela.backend.shared.module.DiscountCatalogItem;
import com.red_escuela.backend.shared.module.DiscountCatalogPort;
import com.red_escuela.backend.shared.module.DiscountCostEstimate;
import com.red_escuela.backend.shared.module.DiscountCostQuery;
import com.red_escuela.backend.shared.module.DiscountEnrollmentKind;
import com.red_escuela.backend.shared.module.DiscountGrantOutcome;
import com.red_escuela.backend.shared.module.DiscountGrantPort;
import com.red_escuela.backend.shared.module.DiscountGrantRequest;
import com.red_escuela.backend.shared.module.DiscountTerms;
import com.red_escuela.backend.shared.pricing.OfferingReference;
import com.red_escuela.backend.shared.time.MutableClock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Tag("D-073")
@Tag("D-129")
@Tag("D-130")
@Tag("D-165")
class DiscountPortsIT extends AbstractIntegrationTest {
    private static final LocalDate TODAY = LocalDate.of(2027, 3, 10);

    @Autowired
    private DiscountGrantPort grantPort;
    @Autowired
    private DiscountCatalogPort catalogPort;
    @Autowired
    private BillingOperationPipeline pipeline;
    @Autowired
    private CreateDiscountDefinitionOperation createDefinitionOperation;
    @Autowired
    private StudentDiscountRepository repository;
    @Autowired
    private IssuingScenarioFactory factory;
    @Autowired
    private TransactionTemplate transactionTemplate;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private PersonRepository personRepository;
    @Autowired
    private AddressRepository addressRepository;
    @Autowired
    private RoleRepository roleRepository;

    private Person director;
    private Person administrative;
    private IssuingScenarioFactory.Offering offering;
    private IssuingScenarioFactory.Learner learner;
    private DiscountDefinition scholarship;
    private final List<Long> definitionIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        MutableClock.INSTANCE.setDate(TODAY);
        director = persistPerson("dp.director", "DIRECTOR");
        administrative = persistPerson("dp.administrative", "ADMINISTRATIVO");
        offering = factory.newProgram(Currency.ARS, 80000, 50000);
        Long templateId = factory.newTemplate(offering, 2027);
        Long cohortId = factory.newCohort(templateId, CohortIntake.FIRST, LocalDate.of(2027, 3, 1), Percentage.ofPoints(BigDecimal.ZERO));
        learner = factory.newLearner(offering, cohortId);
        authenticateAs(director);
        scholarship = createDefinition(DiscountDraftBuilder.scholarship().named("Beca de puertos").availableFrom(TODAY.minusDays(30)).build());
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        jdbc.execute("alter table student_discount_status_change disable trigger trg_student_discount_status_change_append_only");
        jdbc.execute("alter table invoice_discount disable trigger trg_invoice_discount_immutable_when_issued");
        jdbc.update("delete from invoice_discount where student_discount_id in (select id from student_discount where student_id = ?)", learner.studentId());
        jdbc.update("delete from student_discount_status_change where student_discount_id in (select id from student_discount where student_id = ?)", learner.studentId());
        jdbc.update("delete from student_discount where student_id = ?", learner.studentId());
        jdbc.execute("alter table invoice_discount enable trigger trg_invoice_discount_immutable_when_issued");
        jdbc.execute("alter table student_discount_status_change enable trigger trg_student_discount_status_change_append_only");
        String people = director.getId() + "," + administrative.getId();
        jdbc.update("delete from authorization_request_status_change where authorization_request_id in (select id from authorization_request where requested_by_id in (" + people + "))");
        jdbc.update("delete from authorization_request where requested_by_id in (" + people + ")");
        jdbc.execute("alter table discount_definition_status_change disable trigger trg_discount_definition_status_change_append_only");
        try {
            definitionIds.forEach(id -> {
                jdbc.update("delete from discount_definition_status_change where discount_definition_id = ?", id);
                jdbc.update("delete from discount_definition where id = ?", id);
            });
        } finally {
            jdbc.execute("alter table discount_definition_status_change enable trigger trg_discount_definition_status_change_append_only");
        }
        definitionIds.clear();
    }

    private Person persistPerson(String prefix, String roleName) {
        return transactionTemplate.execute(status -> {
            Person person = new Person();
            String username = prefix + "." + System.nanoTime();
            person.setUsername(username);
            person.setDni(Long.toString(Math.abs((long) username.hashCode())));
            person.setName("Persona");
            person.setLastname("Prueba");
            person.setEmail(username + "@example.com");
            person.setAddress(addressRepository.save(new Address()));
            person.setStatus(StatusType.ACTIVE);
            person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
            return personRepository.save(person);
        });
    }

    private void authenticateAs(Person person) {
        String authority = "ROLE_" + person.getRoles().iterator().next().getName();
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(person.getId().toString(), null, authority));
    }

    @SuppressWarnings("unchecked")
    private DiscountDefinition createDefinition(com.red_escuela.backend.billing.discount.domain.DiscountDefinitionDraft draft) {
        DiscountDefinition definition = ((BillingOperationOutcome.Processed<DiscountDefinition>) pipeline.runOperation(createDefinitionOperation,
                CreateDiscountDefinitionCommand.byPerson(draft, director.getId(), true))).result();
        definitionIds.add(definition.getId());
        return definition;
    }

    private DiscountGrantRequest grantRequest(Optional<YearMonth> from) {
        return new DiscountGrantRequest(DiscountEnrollmentKind.PROGRAM, learner.programEnrollmentId(), scholarship.getId(),
                Optional.of(DiscountTerms.ofPercentage(Percentage.ofPoints(new BigDecimal("30")))), from, Optional.empty(), Optional.empty(), "Oferta aprobada por Dirección");
    }

    private List<StudentDiscount> discountsOfLearner() {
        return repository.findByProgramEnrollmentIdAndStatus(learner.programEnrollmentId(), StudentDiscountStatus.ACTIVE);
    }

    @Test
    void aDirectorGrantCreatesTheScholarshipThroughTheNormalCircuitAndAReplayCreatesNothingNew() {
        authenticateAs(director);

        DiscountGrantOutcome first = grantPort.grant(grantRequest(Optional.empty()));
        DiscountGrantOutcome replay = grantPort.grant(grantRequest(Optional.empty()));

        assertThat(first).isInstanceOf(DiscountGrantOutcome.Granted.class);
        Long discountId = ((DiscountGrantOutcome.Granted) first).studentDiscountId();
        assertThat(replay).isEqualTo(new DiscountGrantOutcome.AlreadyGranted(discountId));
        List<StudentDiscount> discounts = discountsOfLearner();
        assertThat(discounts).hasSize(1);
        StudentDiscount discount = discounts.get(0);
        assertThat(discount.getId()).isEqualTo(discountId);
        assertThat(discount.getOrigin()).isEqualTo(StudentDiscountOrigin.DIRECT_GRANT);
        assertThat(discount.getDiscountDefinitionId()).isEqualTo(scholarship.getId());
        assertThat(discount.getFromPeriod()).isEqualTo(YearMonth.of(2027, 3));
        assertThat(discount.getGrantedById()).isEqualTo(director.getId());
    }

    @Test
    void anAdministrativeGrantLeavesAPendingRequestAndNoDiscount() {
        authenticateAs(administrative);

        DiscountGrantOutcome outcome = grantPort.grant(grantRequest(Optional.of(YearMonth.of(2027, 4))));

        assertThat(outcome).isInstanceOf(DiscountGrantOutcome.AwaitingAuthorization.class);
        assertThat(discountsOfLearner()).isEmpty();
    }

    @Test
    void aStartOutsideTheLectiveYearIsRejectedWithTheBillingRuleAndNothingIsGranted() {
        authenticateAs(director);

        DiscountGrantOutcome outcome = grantPort.grant(grantRequest(Optional.of(YearMonth.of(2027, 1))));

        assertThat(outcome).isInstanceOf(DiscountGrantOutcome.Rejected.class);
        assertThat(((DiscountGrantOutcome.Rejected) outcome).code()).isEqualTo("INVALID_SCHOLARSHIP_PERIOD");
        assertThat(discountsOfLearner()).isEmpty();
    }

    @Test
    void aSecondDifferentScholarshipOverlappingTheFirstIsRejectedAndTheFirstOneStays() {
        authenticateAs(director);
        DiscountGrantOutcome first = grantPort.grant(grantRequest(Optional.empty()));
        DiscountGrantRequest other = new DiscountGrantRequest(DiscountEnrollmentKind.PROGRAM, learner.programEnrollmentId(), scholarship.getId(),
                Optional.of(DiscountTerms.ofPercentage(Percentage.ofPoints(new BigDecimal("60")))), Optional.empty(), Optional.empty(), Optional.empty(), "Otra oferta");

        DiscountGrantOutcome second = grantPort.grant(other);

        assertThat(first).isInstanceOf(DiscountGrantOutcome.Granted.class);
        assertThat(second).isInstanceOf(DiscountGrantOutcome.Rejected.class);
        assertThat(((DiscountGrantOutcome.Rejected) second).code()).isEqualTo("STUDENT_DISCOUNT_OVERLAP");
        assertThat(discountsOfLearner()).hasSize(1);
    }

    @Test
    void anUnknownEnrollmentIsRejected() {
        authenticateAs(director);
        DiscountGrantRequest request = new DiscountGrantRequest(DiscountEnrollmentKind.PROGRAM, 987654321L, scholarship.getId(),
                Optional.of(DiscountTerms.ofPercentage(Percentage.ofPoints(new BigDecimal("30")))), Optional.empty(), Optional.empty(), Optional.empty(), "Oferta aprobada");

        DiscountGrantOutcome outcome = grantPort.grant(request);

        assertThat(outcome).isInstanceOf(DiscountGrantOutcome.Rejected.class);
        assertThat(((DiscountGrantOutcome.Rejected) outcome).code()).isEqualTo("ENROLLMENT_NOT_FOUND");
    }

    @Test
    void theCatalogListsTheScholarshipUnderInstallmentsAndRetentionAndNotUnderFullPayment() {
        assertThat(catalogPort.listAvailable(DiscountBudgetCategory.INSTALLMENTS)).extracting(DiscountCatalogItem::discountDefinitionId).contains(scholarship.getId());
        assertThat(catalogPort.listAvailable(DiscountBudgetCategory.RETENTION)).extracting(DiscountCatalogItem::discountDefinitionId).contains(scholarship.getId());
        assertThat(catalogPort.listAvailable(DiscountBudgetCategory.FULL_PAYMENT)).extracting(DiscountCatalogItem::discountDefinitionId).doesNotContain(scholarship.getId());
    }

    @Test
    void theCostEstimateOfAScholarshipUsesTheEffectiveInstallmentPriceOfTheProgram() {
        DiscountCostEstimate estimate = catalogPort.estimateCost(new DiscountCostQuery(scholarship.getId(), OfferingReference.ofProgram(offering.programId()),
                Optional.of(DiscountTerms.ofPercentage(Percentage.ofPoints(new BigDecimal("30")))), 4));

        assertThat(estimate.status()).isEqualTo(DiscountCostEstimate.Status.ESTIMATED);
        assertThat(estimate.cost().orElseThrow().amount()).isEqualByComparingTo("96000.00");
        assertThat(estimate.cost().orElseThrow().currency()).isEqualTo(Currency.ARS);
    }
}
