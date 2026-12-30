package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.dto.ExamBoardSettingsResponse;
import com.red_escuela.backend.evaluation.dto.UpdateExamBoardSettingsRequest;
import com.red_escuela.backend.evaluation.entity.ExamBoardSettings;
import com.red_escuela.backend.evaluation.repository.ExamBoardSettingsRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExamBoardSettingsEditor {

    private final ExamBoardSettingsRepository repository;
    private final CurrentActorFinder currentActorFinder;
    private final AuditTrail auditTrail;

    public ExamBoardSettingsEditor(ExamBoardSettingsRepository repository, CurrentActorFinder currentActorFinder,
                                   AuditTrail auditTrail) {
        this.repository = repository;
        this.currentActorFinder = currentActorFinder;
        this.auditTrail = auditTrail;
    }

    @Transactional(readOnly = true)
    public ExamBoardSettingsResponse read() {
        return describe(currentSettings());
    }

    @Transactional
    public ExamBoardSettingsResponse change(UpdateExamBoardSettingsRequest request) {
        ExamBoardSettings settings = currentSettings();
        ExamBoardSettingsResponse before = describe(settings);
        settings.setRegistrationClosesDaysBefore(request.registrationClosesDaysBefore());
        settings.setDefaultPresidentMode(request.defaultPresidentMode());
        settings.setUpdatedAt(ApplicationTime.now());
        settings.setUpdatedById(currentActorFinder.currentPersonId());
        repository.save(settings);
        ExamBoardSettingsResponse after = describe(settings);
        auditTrail.record(new AuditRecord(AuditAction.EXAM_BOARD_SETTINGS_CHANGED, AuditEntityType.INSTITUTE_SETTING,
                (long) ExamBoardSettings.SINGLETON_ID, summarize(before), summarize(after), null));
        return after;
    }

    private ExamBoardSettings currentSettings() {
        return repository.findById(ExamBoardSettings.SINGLETON_ID).orElseGet(ExamBoardSettings::new);
    }

    private ExamBoardSettingsResponse describe(ExamBoardSettings settings) {
        return new ExamBoardSettingsResponse(settings.getRegistrationClosesDaysBefore(), settings.getDefaultPresidentMode());
    }

    private String summarize(ExamBoardSettingsResponse settings) {
        return "registrationClosesDaysBefore=" + settings.registrationClosesDaysBefore()
                + ", defaultPresidentMode=" + settings.defaultPresidentMode();
    }
}
