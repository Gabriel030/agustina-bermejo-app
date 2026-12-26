package com.red_escuela.backend.billing.collections.service;

import com.red_escuela.backend.billing.collections.repository.StudentUnpaidDocumentsQuery;
import com.red_escuela.backend.billing.collections.repository.StudentUnpaidDocumentsQuery.UnprotectedUnpaidDocument;
import com.red_escuela.backend.billing.configuration.domain.LatePaymentTerms;
import com.red_escuela.backend.billing.configuration.service.BillingConfigurationReader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Tag("D-288")
@Tag("D-331")
class StudentOverdueDebtFinderTest {

    private static final Long STUDENT_ID = 4L;
    private static final LocalDate TODAY = LocalDate.of(2027, 4, 20);
    private static final LocalDate FLOOR = LocalDate.of(2027, 4, 5);

    private final StudentUnpaidDocumentsQuery query = mock(StudentUnpaidDocumentsQuery.class);
    private final PendingReceiptProtectionWindow protectionWindow = mock(PendingReceiptProtectionWindow.class);
    private final BillingConfigurationReader configurationReader = mock(BillingConfigurationReader.class);
    private StudentOverdueDebtFinder finder;

    @BeforeEach
    void setUp() {
        when(protectionWindow.earliestProtectedUploadDateAsOf(TODAY)).thenReturn(FLOOR);
        finder = new StudentOverdueDebtFinder(query, protectionWindow, configurationReader);
    }

    private void graceOf(LocalDate dueDate, int graceDays) {
        LatePaymentTerms terms = mock(LatePaymentTerms.class);
        when(terms.gracePeriodDays()).thenReturn(graceDays);
        when(configurationReader.findLatePaymentSettingsEffectiveOn(dueDate)).thenReturn(Optional.of(terms));
    }

    private void unpaid(LocalDate dueDate, boolean markedOverdue) {
        when(query.findUnprotectedDueBefore(STUDENT_ID, TODAY, FLOOR)).thenReturn(List.of(new UnprotectedUnpaidDocument(1L, dueDate, markedOverdue)));
    }

    @Test
    void theLastDayOfTheGracePeriodIsNotOverdueYet() {
        LocalDate dueDate = TODAY.minusDays(5);
        graceOf(dueDate, 5);
        unpaid(dueDate, false);

        assertThat(finder.hasOverdueDebt(STUDENT_ID, TODAY)).isFalse();
    }

    @Test
    void theDayAfterTheGracePeriodIsOverdue() {
        LocalDate dueDate = TODAY.minusDays(6);
        graceOf(dueDate, 5);
        unpaid(dueDate, false);

        assertThat(finder.hasOverdueDebt(STUDENT_ID, TODAY)).isTrue();
    }

    @Test
    void theGraceOfTheVersionInEffectOnTheDueDateRules() {
        LocalDate dueDate = TODAY.minusDays(6);
        graceOf(dueDate, 10);
        unpaid(dueDate, false);

        assertThat(finder.hasOverdueDebt(STUDENT_ID, TODAY)).isFalse();
    }

    @Test
    void aDocumentAlreadyMarkedOverdueCountsEvenInsideTheCurrentGrace() {
        LocalDate dueDate = TODAY.minusDays(2);
        graceOf(dueDate, 10);
        unpaid(dueDate, true);

        assertThat(finder.hasOverdueDebt(STUDENT_ID, TODAY)).isTrue();
    }

    @Test
    void withoutAnyLatePaymentVersionTheDayAfterTheDueDateIsOverdue() {
        LocalDate dueDate = TODAY.minusDays(1);
        when(configurationReader.findLatePaymentSettingsEffectiveOn(any())).thenReturn(Optional.empty());
        when(configurationReader.findFirstLatePaymentSettings()).thenReturn(Optional.empty());
        unpaid(dueDate, false);

        assertThat(finder.hasOverdueDebt(STUDENT_ID, TODAY)).isTrue();
    }

    @Test
    void withoutUnpaidDocumentsThereIsNoDebt() {
        when(query.findUnprotectedDueBefore(STUDENT_ID, TODAY, FLOOR)).thenReturn(List.of());

        assertThat(finder.hasOverdueDebt(STUDENT_ID, TODAY)).isFalse();
    }

    @Test
    void invoicesBeingPaidDoNotCountAsOverdueDocuments() {
        LocalDate dueDate = TODAY.minusDays(30);
        graceOf(dueDate, 0);
        when(query.findUnprotectedDueBefore(STUDENT_ID, TODAY, TODAY.plusDays(1))).thenReturn(List.of(
                new UnprotectedUnpaidDocument(1L, dueDate, true), new UnprotectedUnpaidDocument(2L, dueDate, true), new UnprotectedUnpaidDocument(3L, dueDate, true)));

        assertThat(finder.countOverdueDocumentsCountingPendingReceipts(STUDENT_ID, TODAY, Set.of(), Set.of())).isEqualTo(3);
        assertThat(finder.countOverdueDocumentsCountingPendingReceipts(STUDENT_ID, TODAY, Set.of(), Set.of(1L, 3L))).isEqualTo(1);
    }

    @Test
    @Tag("D-549")
    void overdueDocumentWithAReceiptUnderReviewStillCountsAsDebt() {
        LocalDate dueDate = TODAY.minusDays(30);
        graceOf(dueDate, 0);
        when(query.findUnprotectedDueBefore(STUDENT_ID, TODAY, TODAY.plusDays(1))).thenReturn(List.of(
                new UnprotectedUnpaidDocument(1L, dueDate, true, new BigDecimal("100.00"), "ARS", "INSTALLMENT", true)));

        assertThat(finder.countOverdueDocumentsCountingPendingReceipts(STUDENT_ID, TODAY, Set.of(), Set.of())).isEqualTo(1);
    }

    @Test
    void overdueDetailSumsOnlyArsAmountsOfCountedTypesAndFlagsDocumentsUnderReview() {
        LocalDate dueDate = TODAY.minusDays(30);
        graceOf(dueDate, 0);
        when(query.findUnprotectedDueBefore(STUDENT_ID, TODAY, TODAY.plusDays(1))).thenReturn(List.of(
                new UnprotectedUnpaidDocument(1L, dueDate, true, new BigDecimal("100.50"), "ARS", "INSTALLMENT", false),
                new UnprotectedUnpaidDocument(2L, dueDate, false, new BigDecimal("200.25"), "ARS", "INSTALLMENT", true),
                new UnprotectedUnpaidDocument(3L, dueDate, true, new BigDecimal("50.00"), "USD", "INSTALLMENT", false),
                new UnprotectedUnpaidDocument(4L, dueDate, true, new BigDecimal("999.00"), "ARS", "LATE_FEE", false)));

        StudentOverdueDebtFinder.OverdueDocumentsDetail detail = finder.describeOverdueDocumentsCountingPendingReceipts(STUDENT_ID, TODAY, Set.of("INSTALLMENT"));

        assertThat(detail.arsOutstandingAmount()).isEqualByComparingTo("300.75");
        assertThat(detail.anyUnderReview()).isTrue();
    }

    @Test
    void overdueDetailWithoutDocumentsIsZeroAndNotUnderReview() {
        when(query.findUnprotectedDueBefore(STUDENT_ID, TODAY, TODAY.plusDays(1))).thenReturn(List.of());

        StudentOverdueDebtFinder.OverdueDocumentsDetail detail = finder.describeOverdueDocumentsCountingPendingReceipts(STUDENT_ID, TODAY, Set.of());

        assertThat(detail.arsOutstandingAmount()).isEqualByComparingTo("0");
        assertThat(detail.anyUnderReview()).isFalse();
    }
}
