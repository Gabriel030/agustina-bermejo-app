package com.red_escuela.backend.billing.discount.service;

import com.red_escuela.backend.billing.discount.DiscountDraftBuilder;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinition;
import com.red_escuela.backend.billing.discount.domain.EnrollmentReference;
import com.red_escuela.backend.billing.discount.domain.StudentDiscount;
import com.red_escuela.backend.billing.discount.domain.StudentDiscountGrantPreview;
import com.red_escuela.backend.billing.discount.domain.StudentDiscountGrantRequest;
import com.red_escuela.backend.billing.discount.domain.StudentDiscountStatus;
import com.red_escuela.backend.billing.discount.exception.EnrollmentNotFoundForDiscountException;
import com.red_escuela.backend.billing.discount.repository.DiscountDefinitionRepository;
import com.red_escuela.backend.billing.discount.repository.StudentDiscountRepository;
import com.red_escuela.backend.billing.invoice.domain.DiscountType;
import com.red_escuela.backend.billing.invoice.domain.InvoiceType;
import com.red_escuela.backend.billing.operation.BillingOperationOutcome;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.MonetaryAdjustment;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.domain.policy.PolicyViolation;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import com.red_escuela.backend.shared.module.DiscountEnrollmentKind;
import com.red_escuela.backend.shared.module.DiscountGrantOutcome;
import com.red_escuela.backend.shared.module.DiscountGrantRequest;
import com.red_escuela.backend.shared.module.DiscountTerms;
import com.red_escuela.backend.shared.module.EnrollmentFeeDiscountGrantRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@Tag("D-073")
@Tag("D-129")
@Tag("D-165")
class DiscountGrantPortAdapterTest {
    private static final LocalDate TODAY = LocalDate.of(2031, 3, 10);
    private static final YearMonth NEXT = YearMonth.of(2031, 3);
    private static final EnrollmentReference ENROLLMENT = EnrollmentReference.ofProgram(11L);
    private static final MonetaryAdjustment THIRTY = new MonetaryAdjustment.Proportional(Percentage.ofPoints(new BigDecimal("30")));

    private final StudentDiscountOperationRunner runner = mock(StudentDiscountOperationRunner.class);
    private final DiscountDefinitionRepository definitionRepository = mock(DiscountDefinitionRepository.class);
    private final StudentDiscountRepository repository = mock(StudentDiscountRepository.class);
    private final NextMonthlyInstallmentPeriodQuery nextInstallmentQuery = mock(NextMonthlyInstallmentPeriodQuery.class);
    private final CurrentBillingModePort billingMode = mock(CurrentBillingModePort.class);
    private final Clock clock = Clock.fixed(TODAY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private final DiscountGrantPortAdapter adapter = new DiscountGrantPortAdapter(runner, definitionRepository, repository, nextInstallmentQuery, billingMode, clock);

    @BeforeEach
    void setUp() {
        when(billingMode.currentMode()).thenReturn(BillingMode.FULL);
        when(nextInstallmentQuery.findNextMonthlyInstallmentPeriod(ENROLLMENT, TODAY)).thenReturn(NEXT);
        when(repository.findByProgramEnrollmentIdAndStatusInOrderByIdAsc(eq(11L), any())).thenReturn(List.of());
    }

    private static DiscountDefinition definitionOf(long id, DiscountDraftBuilder builder) {
        DiscountDefinition definition = DiscountDefinition.publishDiscountDefinition(builder.build(), 1L, Instant.parse("2031-03-01T10:00:00Z"));
        ReflectionTestUtils.setField(definition, "id", id);
        return definition;
    }

    private static DiscountGrantRequest request(long definitionId) {
        return new DiscountGrantRequest(DiscountEnrollmentKind.PROGRAM, 11L, definitionId, Optional.of(DiscountTerms.ofPercentage(Percentage.ofPoints(new BigDecimal("30")))),
                Optional.empty(), Optional.empty(), "Oferta aprobada");
    }

    private static StudentDiscountGrantPreview allowedPreview() {
        return new StudentDiscountGrantPreview(List.of(), DiscountType.SCHOLARSHIP, InvoiceType.MONTHLY_INSTALLMENT, THIRTY, NEXT, null, NEXT, 0, 1, 1L, false, false, null, false);
    }

    private static StudentDiscount discountOf(long id, long definitionId, YearMonth from, MonetaryAdjustment calculation) {
        StudentDiscount discount = mock(StudentDiscount.class);
        when(discount.getId()).thenReturn(id);
        when(discount.getDiscountDefinitionId()).thenReturn(definitionId);
        when(discount.getDiscountType()).thenReturn(DiscountType.SCHOLARSHIP);
        when(discount.getApplicableInvoiceType()).thenReturn(InvoiceType.MONTHLY_INSTALLMENT);
        when(discount.getFromPeriod()).thenReturn(from);
        when(discount.getCalculation()).thenReturn(calculation);
        when(discount.getStatus()).thenReturn(StudentDiscountStatus.ACTIVE);
        when(discount.getCurrency()).thenReturn(Currency.ARS);
        return discount;
    }

    private void scholarshipExists() {
        when(definitionRepository.findById(1L)).thenReturn(Optional.of(definitionOf(1L, DiscountDraftBuilder.scholarship())));
    }

    private static StudentDiscountGrantRequest expectedGrantRequest() {
        return new StudentDiscountGrantRequest(DiscountType.SCHOLARSHIP, 1L, THIRTY, InvoiceType.MONTHLY_INSTALLMENT, NEXT, null, "Oferta aprobada");
    }

    @Test
    void grantingWithoutFullBillingIsRejectedBeforeTouchingAnything() {
        when(billingMode.currentMode()).thenReturn(BillingMode.MIRROR);

        DiscountGrantOutcome outcome = adapter.grant(request(1L));

        assertThat(outcome).isEqualTo(new DiscountGrantOutcome.Rejected("BILLING_MODE_NOT_FULL", "La facturación no está en modo completo."));
        verifyNoInteractions(runner, definitionRepository);
    }

    @Test
    void anUnknownDefinitionIsRejected() {
        when(definitionRepository.findById(1L)).thenReturn(Optional.empty());

        assertThat(adapter.grant(request(1L))).isInstanceOf(DiscountGrantOutcome.Rejected.class)
                .extracting(outcome -> ((DiscountGrantOutcome.Rejected) outcome).code()).isEqualTo("DISCOUNT_DEFINITION_NOT_FOUND");
    }

    @Test
    void aDefinitionThatIsNotAScholarshipIsRejectedAsNotGrantable() {
        when(definitionRepository.findById(2L)).thenReturn(Optional.of(definitionOf(2L, DiscountDraftBuilder.annualUpfront().withPercent("10"))));

        assertThat(adapter.grant(request(2L))).isInstanceOf(DiscountGrantOutcome.Rejected.class)
                .extracting(outcome -> ((DiscountGrantOutcome.Rejected) outcome).code()).isEqualTo("DISCOUNT_NOT_GRANTABLE");
        verifyNoInteractions(runner);
    }

    @Test
    void aScholarshipWithoutCalculationAndWithoutOfferedTermsIsRejected() {
        scholarshipExists();
        DiscountGrantRequest withoutTerms = new DiscountGrantRequest(DiscountEnrollmentKind.PROGRAM, 11L, 1L, Optional.empty(), Optional.empty(), Optional.empty(), "Oferta aprobada");

        assertThat(adapter.grant(withoutTerms)).isInstanceOf(DiscountGrantOutcome.Rejected.class)
                .extracting(outcome -> ((DiscountGrantOutcome.Rejected) outcome).code()).isEqualTo("DISCOUNT_TERMS_REQUIRED");
    }

    @Test
    void anAllowedGrantRunsThroughBillingStartingAtTheNextInstallment() {
        scholarshipExists();
        StudentDiscount saved = discountOf(50L, 1L, NEXT, THIRTY);
        when(runner.previewGrant(ENROLLMENT, expectedGrantRequest())).thenReturn(allowedPreview());
        when(runner.runGrant(ENROLLMENT, expectedGrantRequest())).thenReturn(new BillingOperationOutcome.Processed<>(saved));

        assertThat(adapter.grant(request(1L))).isEqualTo(new DiscountGrantOutcome.Granted(50L));
    }

    @Test
    void aGrantProposedByANonDirectorStaysAwaitingAuthorization() {
        scholarshipExists();
        when(runner.previewGrant(ENROLLMENT, expectedGrantRequest())).thenReturn(allowedPreview());
        when(runner.runGrant(ENROLLMENT, expectedGrantRequest())).thenReturn(new BillingOperationOutcome.AwaitingAuthorization<>(77L));

        assertThat(adapter.grant(request(1L))).isEqualTo(new DiscountGrantOutcome.AwaitingAuthorization(77L));
    }

    @Test
    void aBillingRuleViolationBecomesARejectionAndNeverRunsTheGrant() {
        scholarshipExists();
        StudentDiscountGrantPreview denied = new StudentDiscountGrantPreview(List.of(new PolicyViolation("SCHOLARSHIP_NOT_AVAILABLE_WITH_ANNUAL_UPFRONT", "Rige el pago anual.")),
                DiscountType.SCHOLARSHIP, InvoiceType.MONTHLY_INSTALLMENT, THIRTY, NEXT, null, NEXT, 0, 1, 1L, true, false, null, false);
        when(runner.previewGrant(ENROLLMENT, expectedGrantRequest())).thenReturn(denied);

        assertThat(adapter.grant(request(1L))).isEqualTo(new DiscountGrantOutcome.Rejected("SCHOLARSHIP_NOT_AVAILABLE_WITH_ANNUAL_UPFRONT", "Rige el pago anual."));
        verify(runner, never()).runGrant(any(), any());
    }

    @Test
    void aMissingEnrollmentBecomesARejection() {
        scholarshipExists();
        when(runner.previewGrant(any(), any())).thenThrow(new EnrollmentNotFoundForDiscountException("PROGRAM", 11L));

        assertThat(adapter.grant(request(1L))).isInstanceOf(DiscountGrantOutcome.Rejected.class)
                .extracting(outcome -> ((DiscountGrantOutcome.Rejected) outcome).code()).isEqualTo("ENROLLMENT_NOT_FOUND");
    }

    @Test
    void theSameGrantRequestedTwiceReturnsTheExistingDiscountWithoutRunningBillingAgain() {
        scholarshipExists();
        StudentDiscount existing = discountOf(50L, 1L, NEXT, THIRTY);
        when(repository.findByProgramEnrollmentIdAndStatusInOrderByIdAsc(eq(11L), any())).thenReturn(List.of(existing));

        assertThat(adapter.grant(request(1L))).isEqualTo(new DiscountGrantOutcome.AlreadyGranted(50L));
        verifyNoInteractions(runner);
    }

    @Test
    void aDiscountOfAnotherDefinitionOrOtherTermsIsNotTakenAsTheSameGrant() {
        scholarshipExists();
        StudentDiscount otherDefinition = discountOf(51L, 9L, NEXT, THIRTY);
        StudentDiscount otherTerms = discountOf(52L, 1L, NEXT, new MonetaryAdjustment.Proportional(Percentage.ofPoints(new BigDecimal("50"))));
        StudentDiscount saved = discountOf(53L, 1L, NEXT, THIRTY);
        when(repository.findByProgramEnrollmentIdAndStatusInOrderByIdAsc(eq(11L), any())).thenReturn(List.of(otherDefinition, otherTerms));
        when(runner.previewGrant(ENROLLMENT, expectedGrantRequest())).thenReturn(allowedPreview());
        when(runner.runGrant(ENROLLMENT, expectedGrantRequest())).thenReturn(new BillingOperationOutcome.Processed<>(saved));

        assertThat(adapter.grant(request(1L))).isEqualTo(new DiscountGrantOutcome.Granted(53L));
    }

    private static EnrollmentFeeDiscountGrantRequest entryRequest() {
        return new EnrollmentFeeDiscountGrantRequest(DiscountEnrollmentKind.PROGRAM, 11L, DiscountTerms.ofPercentage(Percentage.ofPoints(new BigDecimal("30"))), NEXT, "Ingreso acordado");
    }

    private static StudentDiscountGrantRequest expectedEntryGrantRequest() {
        return new StudentDiscountGrantRequest(DiscountType.INDIVIDUAL, null, THIRTY, InvoiceType.ENROLLMENT_FEE, NEXT, NEXT, "Ingreso acordado");
    }

    private static StudentDiscountGrantPreview allowedEntryPreview() {
        return new StudentDiscountGrantPreview(List.of(), DiscountType.INDIVIDUAL, InvoiceType.ENROLLMENT_FEE, THIRTY, NEXT, NEXT, NEXT, 1, 1, null, false, false, null, false);
    }

    @Test
    void anEntryDiscountRunsThroughBillingAsAnIndividualDiscountOnTheEnrollmentFeeWithoutCatalogDefinition() {
        StudentDiscount saved = discountOf(60L, 1L, NEXT, THIRTY);
        when(runner.previewGrant(ENROLLMENT, expectedEntryGrantRequest())).thenReturn(allowedEntryPreview());
        when(runner.runGrant(ENROLLMENT, expectedEntryGrantRequest())).thenReturn(new BillingOperationOutcome.Processed<>(saved));

        assertThat(adapter.grantEnrollmentFeeDiscount(entryRequest())).isEqualTo(new DiscountGrantOutcome.Granted(60L));
        verifyNoInteractions(definitionRepository);
    }

    @Test
    void anEntryDiscountWithoutFullBillingIsRejectedBeforeTouchingAnything() {
        when(billingMode.currentMode()).thenReturn(BillingMode.MIRROR);

        assertThat(adapter.grantEnrollmentFeeDiscount(entryRequest())).isEqualTo(new DiscountGrantOutcome.Rejected("BILLING_MODE_NOT_FULL", "La facturación no está en modo completo."));
        verifyNoInteractions(runner);
    }

    @Test
    void anEntryDiscountAlreadyGrantedWithTheSameTermsAndPeriodIsReturnedWithoutRunningBillingAgain() {
        StudentDiscount existing = mock(StudentDiscount.class);
        when(existing.getId()).thenReturn(61L);
        when(existing.getDiscountDefinitionId()).thenReturn(null);
        when(existing.getDiscountType()).thenReturn(DiscountType.INDIVIDUAL);
        when(existing.getApplicableInvoiceType()).thenReturn(InvoiceType.ENROLLMENT_FEE);
        when(existing.getFromPeriod()).thenReturn(NEXT);
        when(existing.getCalculation()).thenReturn(THIRTY);
        when(repository.findByProgramEnrollmentIdAndStatusInOrderByIdAsc(eq(11L), any())).thenReturn(List.of(existing));

        assertThat(adapter.grantEnrollmentFeeDiscount(entryRequest())).isEqualTo(new DiscountGrantOutcome.AlreadyGranted(61L));
        verifyNoInteractions(runner);
    }

    @Test
    void anEntryDiscountViolatingABillingRuleIsRejectedWithItsCodeAndNeverRunsTheGrant() {
        StudentDiscountGrantPreview denied = new StudentDiscountGrantPreview(List.of(new PolicyViolation("ENROLLMENT_FEE_ALREADY_ISSUED", "Ya está emitida.")),
                DiscountType.INDIVIDUAL, InvoiceType.ENROLLMENT_FEE, THIRTY, NEXT, NEXT, NEXT, 1, 1, null, false, true, null, false);
        when(runner.previewGrant(ENROLLMENT, expectedEntryGrantRequest())).thenReturn(denied);

        assertThat(adapter.grantEnrollmentFeeDiscount(entryRequest())).isEqualTo(new DiscountGrantOutcome.Rejected("ENROLLMENT_FEE_ALREADY_ISSUED", "Ya está emitida."));
        verify(runner, never()).runGrant(any(), any());
    }
}
