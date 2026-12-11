package com.red_escuela.backend.billing.examdebtcap.service;

import com.red_escuela.backend.billing.collections.service.StudentOverdueDebtFinder;
import com.red_escuela.backend.billing.examdebtcap.domain.ExamDebtCapSetting;
import com.red_escuela.backend.billing.examdebtcap.exception.ExamRegistrationBlockedByDebtException;
import com.red_escuela.backend.billing.examdebtcap.repository.ExamDebtCapSettingRepository;
import com.red_escuela.backend.evaluation.api.ExamRegistrationDebtGuardPort;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Component
@Transactional(readOnly = true)
public class ExamRegistrationDebtGuardPortAdapter implements ExamRegistrationDebtGuardPort {

    private final CurrentBillingModePort billingMode;
    private final ExamDebtCapSettingRepository settingRepository;
    private final StudentOverdueDebtFinder overdueDebtFinder;
    private final Clock clock;

    public ExamRegistrationDebtGuardPortAdapter(CurrentBillingModePort billingMode, ExamDebtCapSettingRepository settingRepository,
                                                StudentOverdueDebtFinder overdueDebtFinder, Clock clock) {
        this.billingMode = billingMode;
        this.settingRepository = settingRepository;
        this.overdueDebtFinder = overdueDebtFinder;
        this.clock = clock;
    }

    @Override
    public void verifyDebtAllowsRegistration(Long studentId) {
        if (billingMode.currentMode() != BillingMode.FULL) {
            return;
        }
        ExamDebtCapSetting setting = settingRepository.findById(ExamDebtCapSetting.SINGLETON_ID).orElse(null);
        if (setting == null || !setting.isEnabled()) {
            return;
        }
        int overdueInstallments = overdueDebtFinder.summarizeArsOverdueDebtCountingPendingReceipts(List.of(studentId), LocalDate.now(clock))
                .getOrDefault(studentId, new StudentOverdueDebtFinder.OverdueDebtTotals(BigDecimal.ZERO, 0)).overdueInstallments();
        if (overdueInstallments > setting.getMaxOverdueInstallments()) {
            throw new ExamRegistrationBlockedByDebtException(studentId, overdueInstallments, setting.getMaxOverdueInstallments());
        }
    }
}
