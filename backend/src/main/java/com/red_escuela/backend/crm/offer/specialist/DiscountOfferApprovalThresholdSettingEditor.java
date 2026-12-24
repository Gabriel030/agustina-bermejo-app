package com.red_escuela.backend.crm.offer.specialist;

import com.red_escuela.backend.crm.offer.dto.DiscountOfferApprovalThresholdResponse;
import com.red_escuela.backend.crm.offer.entity.DiscountOfferApprovalThresholdSetting;
import com.red_escuela.backend.crm.offer.repository.DiscountOfferApprovalThresholdSettingRepository;
import com.red_escuela.backend.identity.specialist.CurrentPersonService;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DiscountOfferApprovalThresholdSettingEditor {

    private final DiscountOfferApprovalThresholdSettingRepository repository;
    private final CurrentPersonService currentPersonService;
    private final AuditTrail auditTrail;

    public DiscountOfferApprovalThresholdSettingEditor(DiscountOfferApprovalThresholdSettingRepository repository,
                                                       CurrentPersonService currentPersonService, AuditTrail auditTrail) {
        this.repository = repository;
        this.currentPersonService = currentPersonService;
        this.auditTrail = auditTrail;
    }

    @Transactional(readOnly = true)
    public DiscountOfferApprovalThresholdResponse read() {
        return new DiscountOfferApprovalThresholdResponse(currentThreshold());
    }

    @Transactional(readOnly = true)
    public Percentage currentThreshold() {
        return currentSetting().getThresholdShare();
    }

    @Transactional
    public DiscountOfferApprovalThresholdResponse change(Percentage thresholdPercent) {
        DiscountOfferApprovalThresholdSetting setting = currentSetting();
        Percentage before = setting.getThresholdShare();
        setting.setThresholdShare(thresholdPercent);
        setting.setUpdatedAt(ApplicationTime.now());
        setting.setUpdatedById(currentPersonService.resolveCurrentPerson().getId());
        repository.save(setting);
        auditTrail.record(new AuditRecord(AuditAction.DISCOUNT_OFFER_THRESHOLD_CHANGED, AuditEntityType.INSTITUTE_SETTING,
                (long) DiscountOfferApprovalThresholdSetting.SINGLETON_ID, describe(before), describe(thresholdPercent), null));
        return new DiscountOfferApprovalThresholdResponse(thresholdPercent);
    }

    private DiscountOfferApprovalThresholdSetting currentSetting() {
        return repository.findById(DiscountOfferApprovalThresholdSetting.SINGLETON_ID).orElseGet(DiscountOfferApprovalThresholdSetting::new);
    }

    private static String describe(Percentage thresholdShare) {
        return "thresholdPercent=" + thresholdShare.points().stripTrailingZeros().toPlainString();
    }
}
