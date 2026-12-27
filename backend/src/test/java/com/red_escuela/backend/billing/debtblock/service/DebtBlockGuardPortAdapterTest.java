package com.red_escuela.backend.billing.debtblock.service;

import com.red_escuela.backend.billing.collections.service.StudentOverdueDebtFinder;
import com.red_escuela.backend.billing.debtblock.domain.DebtBlockRule;
import com.red_escuela.backend.billing.debtblock.exception.FinalExamRegistrationBlockedByDebtException;
import com.red_escuela.backend.billing.debtblock.exception.SubjectEnrollmentBlockedByDebtException;
import com.red_escuela.backend.billing.debtblock.repository.DebtBlockExceptionRepository;
import com.red_escuela.backend.billing.debtblock.repository.DebtBlockRuleRepository;
import com.red_escuela.backend.billing.invoice.domain.InvoiceType;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import com.red_escuela.backend.shared.module.DebtBlockMode;
import com.red_escuela.backend.shared.module.DebtBlockOverride;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.module.DebtBlockDecision;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@Tag("D-548")
@Tag("D-549")
@Tag("D-550")
class DebtBlockGuardPortAdapterTest {

    private static final ZoneId ZONE = ZoneId.of("UTC");
    private static final LocalDate TODAY = LocalDate.of(2027, 3, 10);
    private static final Long STUDENT_ID = 4L;
    private static final DebtBlockContext FINAL_EXAM = DebtBlockContext.FINAL_EXAM;

    private final CurrentBillingModePort billingMode = mock(CurrentBillingModePort.class);
    private final DebtBlockRuleRepository ruleRepository = mock(DebtBlockRuleRepository.class);
    private final DebtBlockExceptionRepository exceptionRepository = mock(DebtBlockExceptionRepository.class);
    private final StudentOverdueDebtFinder overdueDebtFinder = mock(StudentOverdueDebtFinder.class);
    private DebtBlockGuardPortAdapter guard;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(TODAY.atStartOfDay(ZONE).toInstant(), ZONE);
        guard = new DebtBlockGuardPortAdapter(billingMode, ruleRepository, exceptionRepository, overdueDebtFinder, clock);
        when(billingMode.currentMode()).thenReturn(BillingMode.FULL);
    }

    private void rule(DebtBlockContext context, boolean blocks, int cap, List<InvoiceType> types) {
        DebtBlockRule rule = DebtBlockRule.of(context, blocks, cap, types, LocalDateTime.of(2027, 1, 1, 0, 0), 1L);
        when(ruleRepository.findById(context)).thenReturn(Optional.of(rule));
    }

    private void overdue(int count) {
        when(overdueDebtFinder.countOverdueDocumentsCountingPendingReceipts(eq(STUDENT_ID), eq(TODAY), any(), eq(Set.of()))).thenReturn(count);
    }

    @Test
    void offAndMirrorModesNeverBlockNorQueryDebt() {
        for (BillingMode mode : List.of(BillingMode.OFF, BillingMode.MIRROR)) {
            when(billingMode.currentMode()).thenReturn(mode);
            assertThatCode(() -> guard.verifyAllowed(STUDENT_ID, FINAL_EXAM, DebtBlockOverride.GENERAL)).doesNotThrowAnyException();
        }
        verifyNoInteractions(overdueDebtFinder);
    }

    @Test
    void defaultRuleBlocksWithASingleOverdueDocument() {
        rule(FINAL_EXAM, true, 0, List.of());
        overdue(1);

        assertThatThrownBy(() -> guard.verifyAllowed(STUDENT_ID, FINAL_EXAM, DebtBlockOverride.GENERAL))
                .isInstanceOf(FinalExamRegistrationBlockedByDebtException.class);
    }

    @Test
    void subjectEnrollmentContextRaisesItsOwnException() {
        rule(DebtBlockContext.SUBJECT_ENROLLMENT, true, 0, List.of());
        overdue(1);

        assertThatThrownBy(() -> guard.verifyAllowed(STUDENT_ID, DebtBlockContext.SUBJECT_ENROLLMENT, DebtBlockOverride.GENERAL))
                .isInstanceOf(SubjectEnrollmentBlockedByDebtException.class);
    }

    @Test
    void missingRuleBehavesAsBlockWithCapZero() {
        when(ruleRepository.findById(FINAL_EXAM)).thenReturn(Optional.empty());
        overdue(1);

        assertThatThrownBy(() -> guard.verifyAllowed(STUDENT_ID, FINAL_EXAM, DebtBlockOverride.GENERAL))
                .isInstanceOf(FinalExamRegistrationBlockedByDebtException.class);
    }

    @Test
    void studentWithNothingOverduePasses() {
        rule(FINAL_EXAM, true, 0, List.of());
        overdue(0);

        assertThatCode(() -> guard.verifyAllowed(STUDENT_ID, FINAL_EXAM, DebtBlockOverride.GENERAL)).doesNotThrowAnyException();
    }

    @Test
    void overdueCountEqualToTheCapPassesAndAboveItBlocks() {
        rule(FINAL_EXAM, true, 2, List.of());
        overdue(2);
        assertThatCode(() -> guard.verifyAllowed(STUDENT_ID, FINAL_EXAM, DebtBlockOverride.GENERAL)).doesNotThrowAnyException();

        overdue(3);
        assertThatThrownBy(() -> guard.verifyAllowed(STUDENT_ID, FINAL_EXAM, DebtBlockOverride.GENERAL))
                .isInstanceOf(FinalExamRegistrationBlockedByDebtException.class);
    }

    @Test
    void ruleThatDoesNotBlockLetsAnyDebtThroughWithoutCounting() {
        rule(FINAL_EXAM, false, 0, List.of());

        assertThatCode(() -> guard.verifyAllowed(STUDENT_ID, FINAL_EXAM, DebtBlockOverride.GENERAL)).doesNotThrowAnyException();

        verifyNoInteractions(overdueDebtFinder);
    }

    @Test
    void neverOverrideSkipsTheCheckEvenWhenTheRuleBlocks() {
        rule(FINAL_EXAM, true, 0, List.of());
        overdue(5);

        assertThatCode(() -> guard.verifyAllowed(STUDENT_ID, FINAL_EXAM, new DebtBlockOverride(DebtBlockMode.NEVER, null))).doesNotThrowAnyException();

        verifyNoInteractions(overdueDebtFinder);
    }

    @Test
    void ownCapOverridesTheGeneralRuleEvenWhenItDoesNotBlock() {
        rule(FINAL_EXAM, false, 0, List.of());
        overdue(2);

        assertThatThrownBy(() -> guard.verifyAllowed(STUDENT_ID, FINAL_EXAM, new DebtBlockOverride(DebtBlockMode.OWN_CAP, 1)))
                .isInstanceOf(FinalExamRegistrationBlockedByDebtException.class);
        assertThatCode(() -> guard.verifyAllowed(STUDENT_ID, FINAL_EXAM, new DebtBlockOverride(DebtBlockMode.OWN_CAP, 2))).doesNotThrowAnyException();
    }

    @Test
    void onlyTheRuleCountedInvoiceTypesAreCounted() {
        rule(FINAL_EXAM, true, 0, List.of(InvoiceType.EXAM_FEE, InvoiceType.LATE_FEE));
        overdue(0);

        guard.verifyAllowed(STUDENT_ID, FINAL_EXAM, DebtBlockOverride.GENERAL);

        verify(overdueDebtFinder).countOverdueDocumentsCountingPendingReceipts(STUDENT_ID, TODAY, Set.of("EXAM_FEE", "LATE_FEE"), Set.of());
    }

    @Test
    void invoicesBeingPaidAreHandedToTheDebtCount() {
        rule(DebtBlockContext.SUBJECT_ENROLLMENT, true, 0, List.of());
        when(overdueDebtFinder.countOverdueDocumentsCountingPendingReceipts(STUDENT_ID, TODAY, Set.of(), Set.of(11L, 12L))).thenReturn(0);

        assertThatCode(() -> guard.verifyAllowedWhilePaying(STUDENT_ID, DebtBlockContext.SUBJECT_ENROLLMENT, DebtBlockOverride.GENERAL, List.of(11L, 12L)))
                .doesNotThrowAnyException();
        verify(overdueDebtFinder).countOverdueDocumentsCountingPendingReceipts(STUDENT_ID, TODAY, Set.of(), Set.of(11L, 12L));
    }

    @Test
    void activeExceptionLetsTheStudentThroughWithoutCounting() {
        rule(FINAL_EXAM, true, 0, List.of());
        when(exceptionRepository.existsInEffect(eq(STUDENT_ID), eq(FINAL_EXAM), isNull(), any())).thenReturn(true);

        assertThatCode(() -> guard.verifyAllowed(STUDENT_ID, FINAL_EXAM, DebtBlockOverride.GENERAL)).doesNotThrowAnyException();

        verifyNoInteractions(overdueDebtFinder);
    }

    @Test
    void exceptionForAnotherContextDoesNotUnblock() {
        rule(FINAL_EXAM, true, 0, List.of());
        when(exceptionRepository.existsInEffect(eq(STUDENT_ID), eq(DebtBlockContext.SUBJECT_ENROLLMENT), isNull(), any())).thenReturn(true);
        overdue(1);

        assertThatThrownBy(() -> guard.verifyAllowed(STUDENT_ID, FINAL_EXAM, DebtBlockOverride.GENERAL))
                .isInstanceOf(FinalExamRegistrationBlockedByDebtException.class);
    }

    @Test
    @org.junit.jupiter.api.Tag("D-559")
    void exceptionOfOneTermDoesNotUnblockAnotherTerm() {
        rule(FINAL_EXAM, true, 0, List.of());
        when(exceptionRepository.existsInEffect(eq(STUDENT_ID), eq(FINAL_EXAM), eq(7L), any())).thenReturn(true);
        overdue(1);

        assertThatCode(() -> guard.verifyAllowedInTerm(STUDENT_ID, FINAL_EXAM, DebtBlockOverride.GENERAL, 7L)).doesNotThrowAnyException();
        assertThatThrownBy(() -> guard.verifyAllowedInTerm(STUDENT_ID, FINAL_EXAM, DebtBlockOverride.GENERAL, 8L))
                .isInstanceOf(FinalExamRegistrationBlockedByDebtException.class);
    }

    private void detail(String arsAmount, boolean underReview) {
        when(overdueDebtFinder.describeOverdueDocumentsCountingPendingReceipts(eq(STUDENT_ID), eq(TODAY), any()))
                .thenReturn(new StudentOverdueDebtFinder.OverdueDocumentsDetail(new BigDecimal(arsAmount), underReview));
    }

    @Test
    void decisionOverTheCapIsBlockedWithCountAmountAndReceiptFlag() {
        rule(FINAL_EXAM, true, 1, List.of());
        overdue(2);
        detail("350.50", true);

        DebtBlockDecision decision = guard.decideInTerm(STUDENT_ID, FINAL_EXAM, DebtBlockOverride.GENERAL, null);

        assertThat(decision.allowed()).isFalse();
        assertThat(decision.overdueDocuments()).isEqualTo(2);
        assertThat(decision.overdueAmount()).isEqualTo(Money.of(new BigDecimal("350.50"), Currency.ARS));
        assertThat(decision.paymentUnderReview()).isTrue();
        assertThat(decision.exceptionExpiresAt()).isNull();
    }

    @Test
    void decisionWithinTheCapIsAllowedButKeepsTheDebtFigures() {
        rule(FINAL_EXAM, true, 2, List.of());
        overdue(2);
        detail("80.00", false);

        DebtBlockDecision decision = guard.decideInTerm(STUDENT_ID, FINAL_EXAM, DebtBlockOverride.GENERAL, null);

        assertThat(decision.allowed()).isTrue();
        assertThat(decision.overdueDocuments()).isEqualTo(2);
    }

    @Test
    void decisionWithNoDebtIsAllowedAndNeverAsksForTheDetail() {
        rule(FINAL_EXAM, true, 0, List.of());
        overdue(0);

        DebtBlockDecision decision = guard.decideInTerm(STUDENT_ID, FINAL_EXAM, DebtBlockOverride.GENERAL, null);

        assertThat(decision.allowed()).isTrue();
        assertThat(decision.overdueDocuments()).isZero();
        verify(overdueDebtFinder, never()).describeOverdueDocumentsCountingPendingReceipts(any(), any(), any());
    }

    @Test
    void decisionOffAndMirrorModesAreAllowedWithoutQueryingDebt() {
        for (BillingMode mode : List.of(BillingMode.OFF, BillingMode.MIRROR)) {
            when(billingMode.currentMode()).thenReturn(mode);
            assertThat(guard.decideInTerm(STUDENT_ID, FINAL_EXAM, DebtBlockOverride.GENERAL, null).allowed()).isTrue();
        }
        verifyNoInteractions(overdueDebtFinder);
    }

    @Test
    void decisionWithExceptionInEffectIsAllowedAndCarriesItsExpiry() {
        LocalDateTime expiresAt = LocalDateTime.of(2027, 4, 30, 23, 59);
        rule(FINAL_EXAM, true, 0, List.of());
        when(exceptionRepository.existsInEffect(eq(STUDENT_ID), eq(FINAL_EXAM), eq(7L), any())).thenReturn(true);
        when(exceptionRepository.findLatestExpiryInEffect(eq(STUDENT_ID), eq(FINAL_EXAM), eq(7L), any())).thenReturn(Optional.of(expiresAt));

        DebtBlockDecision decision = guard.decideInTerm(STUDENT_ID, FINAL_EXAM, DebtBlockOverride.GENERAL, 7L);

        assertThat(decision.allowed()).isTrue();
        assertThat(decision.exceptionExpiresAt()).isEqualTo(expiresAt);
    }

    @Test
    void decisionWithNeverOverrideIsAllowedWithoutQueryingDebt() {
        rule(FINAL_EXAM, true, 0, List.of());

        assertThat(guard.decideInTerm(STUDENT_ID, FINAL_EXAM, new DebtBlockOverride(DebtBlockMode.NEVER, null), null).allowed()).isTrue();
        verifyNoInteractions(overdueDebtFinder);
    }
}
