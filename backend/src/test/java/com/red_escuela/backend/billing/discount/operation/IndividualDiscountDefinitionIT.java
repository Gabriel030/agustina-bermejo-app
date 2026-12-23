package com.red_escuela.backend.billing.discount.operation;

import com.red_escuela.backend.billing.discount.DiscountDraftBuilder;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinition;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionDraft;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionType;
import com.red_escuela.backend.billing.discount.domain.StudentDiscount;
import com.red_escuela.backend.billing.discount.domain.StudentDiscountGrantRequest;
import com.red_escuela.backend.billing.discount.domain.StudentDiscountStatus;
import com.red_escuela.backend.billing.discount.exception.InvalidDiscountDefinitionException;
import com.red_escuela.backend.billing.discount.exception.InvalidStudentDiscountException;
import com.red_escuela.backend.billing.invoice.domain.DiscountType;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.InvoiceType;
import com.red_escuela.backend.billing.operation.BillingOperationOutcome;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.module.DiscountBudgetCategory;
import com.red_escuela.backend.shared.module.DiscountCatalogItem;
import com.red_escuela.backend.shared.module.DiscountCatalogPort;
import com.red_escuela.backend.shared.module.DiscountEnrollmentKind;
import com.red_escuela.backend.shared.module.DiscountGrantOutcome;
import com.red_escuela.backend.shared.module.DiscountGrantPort;
import com.red_escuela.backend.shared.module.DiscountGrantRequest;
import com.red_escuela.backend.shared.module.DiscountTerms;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("D-295")
@Tag("D-303")
@Tag("D-384")
class IndividualDiscountDefinitionIT extends AbstractStudentDiscountIssuingIT {

    private static final YearMonth MARCH = YearMonth.of(2027, 3);
    private static final YearMonth APRIL = YearMonth.of(2027, 4);
    private static final YearMonth MAY = YearMonth.of(2027, 5);
    private static final YearMonth JUNE = YearMonth.of(2027, 6);

    @Autowired
    private DiscountGrantPort grantPort;
    @Autowired
    private DiscountCatalogPort catalogPort;
    @Autowired
    private CreateDiscountDefinitionOperation createDefinitionOperation;

    private final List<Long> definitionIds = new ArrayList<>();
    private DiscountDefinition individualDefinition;

    @BeforeEach
    void setUpDefinition() {
        useCohortLearner(Percentage.ofPoints(BigDecimal.ZERO));
        authenticateAs(director);
        individualDefinition = createDefinition(DiscountDraftBuilder.individual().named("Descuento individual de prueba").availableFrom(LocalDate.of(2027, 1, 1)).build());
    }

    @AfterEach
    void tearDownDefinitions() {
        jdbc.execute("alter table student_discount_status_change disable trigger trg_student_discount_status_change_append_only");
        jdbc.execute("alter table invoice_discount disable trigger trg_invoice_discount_immutable_when_issued");
        try {
            learnerStudentIds.forEach(studentId -> {
                jdbc.update("delete from invoice_discount where student_discount_id in (select id from student_discount where student_id = ?)", studentId);
                jdbc.update("delete from student_discount_status_change where student_discount_id in (select id from student_discount where student_id = ?)", studentId);
                jdbc.update("delete from student_discount where student_id = ?", studentId);
            });
        } finally {
            jdbc.execute("alter table student_discount_status_change enable trigger trg_student_discount_status_change_append_only");
            jdbc.execute("alter table invoice_discount enable trigger trg_invoice_discount_immutable_when_issued");
        }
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

    @SuppressWarnings("unchecked")
    private DiscountDefinition createDefinition(DiscountDefinitionDraft draft) {
        DiscountDefinition definition = ((BillingOperationOutcome.Processed<DiscountDefinition>) pipeline.runOperation(createDefinitionOperation,
                CreateDiscountDefinitionCommand.byPerson(draft, director.getId(), true))).result();
        definitionIds.add(definition.getId());
        return definition;
    }

    private DiscountGrantRequest portRequest(String points, YearMonth from) {
        return new DiscountGrantRequest(DiscountEnrollmentKind.PROGRAM, learner.programEnrollmentId(), individualDefinition.getId(),
                Optional.of(DiscountTerms.ofPercentage(Percentage.ofPoints(new BigDecimal(points)))), Optional.of(from), Optional.empty(), Optional.empty(), "Oferta de retención");
    }

    private StudentDiscount grantedThroughThePort(DiscountGrantOutcome outcome) {
        assertThat(outcome).isInstanceOf(DiscountGrantOutcome.Granted.class);
        return discountRepository.findById(((DiscountGrantOutcome.Granted) outcome).studentDiscountId()).orElseThrow();
    }

    @Test
    void anIndividualDefinitionIsStoredWithoutCalculationAndWithoutCohortScope() {
        assertThat(individualDefinition.getDiscountType()).isEqualTo(DiscountDefinitionType.INDIVIDUAL);
        assertThat(individualDefinition.getCalculation()).isNull();
        assertThat(individualDefinition.getProgramCohortId()).isNull();
        assertThat(individualDefinition.getCourseId()).isNull();
    }

    @Test
    void anIndividualDefinitionScopedToACohortIsRejectedAndNothingIsStored() {
        long before = jdbc.queryForObject("select count(*) from discount_definition", Long.class);
        DiscountDefinitionDraft scopedToACohort = DiscountDraftBuilder.individual().forProgram(offering.programId()).forCohort(cohortId).build();

        assertThatThrownBy(() -> createDefinition(scopedToACohort)).isInstanceOf(InvalidDiscountDefinitionException.class);

        assertThat(jdbc.queryForObject("select count(*) from discount_definition", Long.class)).isEqualTo(before);
    }

    @Test
    void theDatabaseRejectsAnIndividualDefinitionScopedToACohortOrACourse() {
        assertThatThrownBy(() -> jdbc.update("""
                insert into discount_definition (name, discount_type, applicable_invoice_type, priority, status, available_from, created_by_process, course_id, created_at)
                values ('Curso', 'INDIVIDUAL', 'MONTHLY_INSTALLMENT', 1, 'ACTIVE', '2027-01-01', 'TEST', 1, now())
                """)).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }

    @Test
    void anIndividualDiscountGrantedThroughThePortIsSavedAsIndividualWithItsDefinitionAndAppearsOnTheNextInstallment() {
        StudentDiscount discount = grantedThroughThePort(grantPort.grant(portRequest("30", APRIL)));

        issueInstallment(MARCH);
        issueInstallment(APRIL);

        assertThat(discount.getDiscountType()).isEqualTo(DiscountType.INDIVIDUAL);
        assertThat(discount.getDiscountDefinitionId()).isEqualTo(individualDefinition.getId());
        assertThat(discount.getApplicableInvoiceType()).isEqualTo(InvoiceType.MONTHLY_INSTALLMENT);
        assertThat(discountsOn(FeeType.MONTHLY_INSTALLMENT, MARCH)).isEmpty();
        var april = onlyDiscountOn(FeeType.MONTHLY_INSTALLMENT, APRIL);
        assertThat(april.get("discount_type")).isEqualTo("INDIVIDUAL");
        assertThat(april.get("student_discount_id")).isEqualTo(discount.getId());
        assertThat(amount(april.get("discount_amount"))).isEqualByComparingTo("24000.00");
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    void grantingTheSameIndividualDiscountTwiceReturnsTheFirstOneAndStoresASingleRow() {
        DiscountGrantOutcome first = grantPort.grant(portRequest("30", APRIL));
        DiscountGrantOutcome replay = grantPort.grant(portRequest("30", APRIL));

        StudentDiscount discount = grantedThroughThePort(first);
        assertThat(replay).isEqualTo(new DiscountGrantOutcome.AlreadyGranted(discount.getId()));
        assertThat(jdbc.queryForObject("select count(*) from student_discount where student_id = ?", Long.class, learner.studentId())).isEqualTo(1L);
    }

    @Test
    void revokingAnIndividualDiscountGrantedThroughThePortRemovesItFromTheFollowingInstallments() {
        StudentDiscount discount = grantedThroughThePort(grantPort.grant(portRequest("30", APRIL)));
        issueInstallment(APRIL);
        today(LocalDate.of(2027, 4, 10));

        StudentDiscount revoked = revokeAsDirector(discount.getId(), "La oferta ya no corresponde");
        issueInstallment(MAY);

        assertThat(revoked.getStatus()).isEqualTo(StudentDiscountStatus.REVOKED);
        assertThat(onlyDiscountOn(FeeType.MONTHLY_INSTALLMENT, APRIL).get("student_discount_id")).isEqualTo(discount.getId());
        assertThat(discountsOn(FeeType.MONTHLY_INSTALLMENT, MAY)).isEmpty();
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    void whenAScholarshipAndAnIndividualDiscountCoverTheSameMonthOnlyTheOneThatLeavesTheLowestPriceIsApplied() {
        StudentDiscount scholarship = grantAsDirector(scholarship("50", APRIL, JUNE));
        StudentDiscount individual = grantedThroughThePort(grantPort.grant(portRequest("30", APRIL)));
        today(LocalDate.of(2027, 3, 1));

        issueInstallment(APRIL);

        var april = onlyDiscountOn(FeeType.MONTHLY_INSTALLMENT, APRIL);
        assertThat(april.get("student_discount_id")).isEqualTo(scholarship.getId());
        assertThat(amount(april.get("discount_amount"))).isEqualByComparingTo("40000.00");
        assertThat(discountRowsOf(individual.getId())).isZero();
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    void anIndividualDefinitionIsListedUnderInstallmentsButNotUnderRetentionAndIsGrantable() {
        List<DiscountCatalogItem> installments = catalogPort.listAvailable(DiscountBudgetCategory.INSTALLMENTS);
        List<DiscountCatalogItem> retention = catalogPort.listAvailable(DiscountBudgetCategory.RETENTION);

        assertThat(installments).filteredOn(item -> item.discountDefinitionId().equals(individualDefinition.getId())).singleElement()
                .satisfies(item -> assertThat(item.grantable()).isTrue());
        assertThat(retention).extracting(DiscountCatalogItem::discountDefinitionId).doesNotContain(individualDefinition.getId());
    }

    @Test
    void anIndividualGrantAgainstAScholarshipDefinitionIsRejected() {
        DiscountDefinition scholarshipDefinition = createDefinition(DiscountDraftBuilder.scholarship().named("Beca de prueba").availableFrom(LocalDate.of(2027, 1, 1)).build());
        StudentDiscountGrantRequest mismatched = new StudentDiscountGrantRequest(DiscountType.INDIVIDUAL, scholarshipDefinition.getId(), percent("30"),
                InvoiceType.MONTHLY_INSTALLMENT, APRIL, null, "Mal tipo");

        assertThatThrownBy(() -> grantAsDirector(mismatched)).isInstanceOf(InvalidStudentDiscountException.class);
        assertThat(jdbc.queryForObject("select count(*) from student_discount where student_id = ?", Long.class, learner.studentId())).isZero();
    }
}
