package com.red_escuela.backend.billing.examdebtcap.service;

import com.red_escuela.backend.billing.collections.service.StudentOverdueDebtFinder;
import com.red_escuela.backend.billing.collections.service.StudentOverdueDebtFinder.OverdueDebtTotals;
import com.red_escuela.backend.billing.examdebtcap.domain.ExamDebtCapSetting;
import com.red_escuela.backend.billing.examdebtcap.exception.ExamRegistrationBlockedByDebtException;
import com.red_escuela.backend.billing.examdebtcap.repository.ExamDebtCapSettingRepository;
import com.red_escuela.backend.shared.module.BillingMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@Tag("D-542")
@Tag("D-543")
class ExamRegistrationDebtGuardPortAdapterTest {

    private static final Long STUDENT_ID = 7L;
    private static final LocalDate TODAY = LocalDate.of(2027, 4, 12);

    private final ExamDebtCapSettingRepository settingRepository = mock(ExamDebtCapSettingRepository.class);
    private final StudentOverdueDebtFinder overdueDebtFinder = mock(StudentOverdueDebtFinder.class);
    private BillingMode mode = BillingMode.FULL;
    private ExamRegistrationDebtGuardPortAdapter guard;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2027-04-12T12:00:00Z"), ZoneOffset.UTC);
        guard = new ExamRegistrationDebtGuardPortAdapter(() -> mode, settingRepository, overdueDebtFinder, clock);
    }

    private void capIs(boolean enabled, int maxOverdueInstallments) {
        ExamDebtCapSetting setting = ExamDebtCapSetting.of(enabled, maxOverdueInstallments, TODAY.atStartOfDay(), null);
        when(settingRepository.findById(ExamDebtCapSetting.SINGLETON_ID)).thenReturn(Optional.of(setting));
    }

    private void studentHasOverdueInstallments(int overdueInstallments) {
        when(overdueDebtFinder.summarizeArsOverdueDebtCountingPendingReceipts(List.of(STUDENT_ID), TODAY))
                .thenReturn(overdueInstallments == 0 ? Map.of() : Map.of(STUDENT_ID, new OverdueDebtTotals(new BigDecimal("48000"), overdueInstallments)));
    }

    @Test
    void disabledCapNeverBlocksEvenWithDebt() {
        capIs(false, 0);
        studentHasOverdueInstallments(5);

        assertThatCode(() -> guard.verifyDebtAllowsRegistration(STUDENT_ID)).doesNotThrowAnyException();
    }

    @Test
    void missingSettingRowBehavesAsDisabled() {
        when(settingRepository.findById(ExamDebtCapSetting.SINGLETON_ID)).thenReturn(Optional.empty());

        assertThatCode(() -> guard.verifyDebtAllowsRegistration(STUDENT_ID)).doesNotThrowAnyException();
        verifyNoInteractions(overdueDebtFinder);
    }

    @ParameterizedTest
    @EnumSource(value = BillingMode.class, names = {"OFF", "MIRROR"})
    void billingWithoutEffectsOnTheStudentNeverBlocks(BillingMode billingMode) {
        mode = billingMode;
        capIs(true, 0);
        studentHasOverdueInstallments(5);

        assertThatCode(() -> guard.verifyDebtAllowsRegistration(STUDENT_ID)).doesNotThrowAnyException();
        verifyNoInteractions(overdueDebtFinder);
        verifyNoInteractions(settingRepository);
    }

    @Test
    void debtAboveTheCapBlocks() {
        capIs(true, 2);
        studentHasOverdueInstallments(3);

        assertThatThrownBy(() -> guard.verifyDebtAllowsRegistration(STUDENT_ID)).isInstanceOf(ExamRegistrationBlockedByDebtException.class);
    }

    @Test
    void debtEqualToTheCapIsAllowed() {
        capIs(true, 2);
        studentHasOverdueInstallments(2);

        assertThatCode(() -> guard.verifyDebtAllowsRegistration(STUDENT_ID)).doesNotThrowAnyException();
    }

    @Test
    void studentWithoutOverdueInstallmentsIsAllowedEvenWithZeroCap() {
        capIs(true, 0);
        studentHasOverdueInstallments(0);

        assertThatCode(() -> guard.verifyDebtAllowsRegistration(STUDENT_ID)).doesNotThrowAnyException();
    }

    @Test
    void zeroCapBlocksAnyOverdueInstallment() {
        capIs(true, 0);
        studentHasOverdueInstallments(1);

        assertThatThrownBy(() -> guard.verifyDebtAllowsRegistration(STUDENT_ID)).isInstanceOf(ExamRegistrationBlockedByDebtException.class);
    }

    @Test
    void pendingReceiptsDoNotUnlockTheRegistration() {
        capIs(true, 0);
        studentHasOverdueInstallments(1);

        assertThatThrownBy(() -> guard.verifyDebtAllowsRegistration(STUDENT_ID)).isInstanceOf(ExamRegistrationBlockedByDebtException.class);

        verify(overdueDebtFinder).summarizeArsOverdueDebtCountingPendingReceipts(List.of(STUDENT_ID), TODAY);
    }
}
