package com.red_escuela.backend.billing.examdebtcap.service;

import com.red_escuela.backend.billing.examdebtcap.dto.ExamDebtCapView;
import com.red_escuela.backend.billing.examdebtcap.domain.ExamDebtCapSetting;
import com.red_escuela.backend.billing.examdebtcap.repository.ExamDebtCapSettingRepository;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExamDebtCapReader {

    private final ExamDebtCapSettingRepository repository;
    private final CurrentBillingModePort billingMode;

    public ExamDebtCapReader(ExamDebtCapSettingRepository repository, CurrentBillingModePort billingMode) {
        this.repository = repository;
        this.billingMode = billingMode;
    }

    @Transactional(readOnly = true)
    public ExamDebtCapView read() {
        return viewOf(repository.findById(ExamDebtCapSetting.SINGLETON_ID).orElseThrow(), billingMode.currentMode());
    }

    public static ExamDebtCapView viewOf(ExamDebtCapSetting setting, BillingMode mode) {
        return new ExamDebtCapView(setting.isEnabled(), setting.getMaxOverdueInstallments(), setting.getVersion(), mode,
                setting.isEnabled() && mode == BillingMode.FULL);
    }
}
