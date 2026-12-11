package com.red_escuela.backend.billing.examdebtcap.service;

import com.red_escuela.backend.billing.examdebtcap.dto.ChangeExamDebtCapRequest;
import com.red_escuela.backend.billing.examdebtcap.dto.ExamDebtCapView;
import com.red_escuela.backend.billing.examdebtcap.domain.ExamDebtCapSetting;
import com.red_escuela.backend.billing.examdebtcap.repository.ExamDebtCapSettingRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class ExamDebtCapChanger {

    private final ExamDebtCapSettingRepository repository;
    private final CurrentBillingModePort billingMode;
    private final CurrentActorFinder currentActorFinder;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public ExamDebtCapChanger(ExamDebtCapSettingRepository repository, CurrentBillingModePort billingMode, CurrentActorFinder currentActorFinder,
                              AuditTrail auditTrail, Clock clock) {
        this.repository = repository;
        this.billingMode = billingMode;
        this.currentActorFinder = currentActorFinder;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public ExamDebtCapView change(ChangeExamDebtCapRequest request) {
        ExamDebtCapSetting setting = repository.findById(ExamDebtCapSetting.SINGLETON_ID).orElseThrow();
        String before = snapshotOf(setting.isEnabled(), setting.getMaxOverdueInstallments());
        setting.change(request.enabled(), request.maxOverdueInstallments(), LocalDateTime.now(clock), currentActorFinder.currentPersonId());
        ExamDebtCapSetting saved = repository.saveAndFlush(setting);
        auditTrail.record(new AuditRecord(AuditAction.EXAM_DEBT_CAP_CHANGED, AuditEntityType.EXAM_DEBT_CAP, (long) ExamDebtCapSetting.SINGLETON_ID,
                before, snapshotOf(saved.isEnabled(), saved.getMaxOverdueInstallments()), request.reason()));
        return ExamDebtCapReader.viewOf(saved, billingMode.currentMode());
    }

    private String snapshotOf(boolean enabled, int maxOverdueInstallments) {
        return "{\"enabled\":" + enabled + ",\"maxOverdueInstallments\":" + maxOverdueInstallments + "}";
    }
}
