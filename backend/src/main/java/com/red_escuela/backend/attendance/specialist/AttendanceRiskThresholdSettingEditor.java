package com.red_escuela.backend.attendance.specialist;

import com.red_escuela.backend.attendance.dto.AttendanceRiskThresholdSettingResponse;
import com.red_escuela.backend.attendance.entity.AttendanceRiskThresholdSetting;
import com.red_escuela.backend.attendance.repository.AttendanceRiskThresholdSettingRepository;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AttendanceRiskThresholdSettingEditor {

    private final AttendanceRiskThresholdSettingRepository repository;
    private final AttendanceActorResolver actorResolver;
    private final AuditTrail auditTrail;

    public AttendanceRiskThresholdSettingEditor(AttendanceRiskThresholdSettingRepository repository,
                                                AttendanceActorResolver actorResolver, AuditTrail auditTrail) {
        this.repository = repository;
        this.actorResolver = actorResolver;
        this.auditTrail = auditTrail;
    }

    @Transactional(readOnly = true)
    public AttendanceRiskThresholdSettingResponse read() {
        AttendanceRiskThresholdSetting setting = currentSetting();
        return new AttendanceRiskThresholdSettingResponse(setting.getNearLimitShare());
    }

    @Transactional
    public AttendanceRiskThresholdSettingResponse change(Percentage nearLimitPercent) {
        AttendanceRiskThresholdSetting setting = currentSetting();
        Percentage before = setting.getNearLimitShare();
        setting.setNearLimitShare(nearLimitPercent);
        setting.setUpdatedAt(ApplicationTime.now());
        setting.setUpdatedById(actorResolver.currentActor().getId());
        repository.save(setting);
        auditTrail.record(new AuditRecord(AuditAction.ATTENDANCE_RISK_THRESHOLD_CHANGED, AuditEntityType.INSTITUTE_SETTING,
                (long) AttendanceRiskThresholdSetting.SINGLETON_ID, describe(before), describe(nearLimitPercent), null));
        return new AttendanceRiskThresholdSettingResponse(nearLimitPercent);
    }

    private AttendanceRiskThresholdSetting currentSetting() {
        return repository.findById(AttendanceRiskThresholdSetting.SINGLETON_ID).orElseGet(AttendanceRiskThresholdSetting::new);
    }

    private static String describe(Percentage nearLimitShare) {
        return "nearLimitPercent=" + nearLimitShare.points().stripTrailingZeros().toPlainString();
    }
}
