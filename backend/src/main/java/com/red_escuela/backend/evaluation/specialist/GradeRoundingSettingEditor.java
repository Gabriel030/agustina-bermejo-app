package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.AcademicReferenceFinder;
import com.red_escuela.backend.evaluation.domain.GradeRoundingInForce;
import com.red_escuela.backend.evaluation.dto.ChangeGradeRoundingRequest;
import com.red_escuela.backend.evaluation.dto.GradeRoundingInForceResponse;
import com.red_escuela.backend.evaluation.dto.GradeRoundingOverviewResponse;
import com.red_escuela.backend.evaluation.dto.GradeRoundingSettingResponse;
import com.red_escuela.backend.evaluation.entity.GradeRoundingSetting;
import com.red_escuela.backend.evaluation.exception.GradeRoundingYearInThePastException;
import com.red_escuela.backend.evaluation.repository.GradeRoundingSettingRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.domain.GradeRoundingRule;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class GradeRoundingSettingEditor {

    private final GradeRoundingSettingRepository repository;
    private final GradeRoundingResolver resolver;
    private final AcademicReferenceFinder academicReferenceFinder;
    private final CurrentActorFinder currentActorFinder;
    private final AuditTrail auditTrail;

    public GradeRoundingSettingEditor(GradeRoundingSettingRepository repository, GradeRoundingResolver resolver,
                                      AcademicReferenceFinder academicReferenceFinder,
                                      CurrentActorFinder currentActorFinder, AuditTrail auditTrail) {
        this.repository = repository;
        this.resolver = resolver;
        this.academicReferenceFinder = academicReferenceFinder;
        this.currentActorFinder = currentActorFinder;
        this.auditTrail = auditTrail;
    }

    @Transactional(readOnly = true)
    public GradeRoundingOverviewResponse readInstitute(Integer year) {
        return overview(null, year);
    }

    @Transactional(readOnly = true)
    public GradeRoundingOverviewResponse readSubject(Long subjectId, Integer year) {
        academicReferenceFinder.findSubject(subjectId);
        return overview(subjectId, year);
    }

    @Transactional
    public GradeRoundingSettingResponse changeInstitute(int effectiveFromYear, ChangeGradeRoundingRequest request) {
        GradeRoundingSetting existing = repository.findBySubjectIdIsNullAndEffectiveFromYear(effectiveFromYear).orElse(null);
        return change(null, effectiveFromYear, request, existing);
    }

    @Transactional
    public GradeRoundingSettingResponse changeSubject(Long subjectId, int effectiveFromYear, ChangeGradeRoundingRequest request) {
        academicReferenceFinder.findSubject(subjectId);
        GradeRoundingSetting existing = repository.findBySubjectIdAndEffectiveFromYear(subjectId, effectiveFromYear).orElse(null);
        return change(subjectId, effectiveFromYear, request, existing);
    }

    private GradeRoundingSettingResponse change(Long subjectId, int effectiveFromYear, ChangeGradeRoundingRequest request,
                                                GradeRoundingSetting existing) {
        int currentYear = ApplicationTime.now().getYear();
        if (effectiveFromYear < currentYear) {
            throw GradeRoundingYearInThePastException.of(effectiveFromYear, currentYear);
        }
        GradeRoundingSetting setting = existing == null ? GradeRoundingSetting.scheduled(subjectId, effectiveFromYear) : existing;
        String before = existing == null ? "" : summarize(existing.rule());
        GradeRoundingRule rule = GradeRoundingRule.of(request.courseworkMode(), request.finalMode(), request.finalDecimals());
        setting.change(rule, ApplicationTime.now(), currentActorFinder.currentPersonId());
        GradeRoundingSetting saved = repository.save(setting);
        recordAudit(subjectId, effectiveFromYear, before, summarize(rule));
        return GradeRoundingSettingResponse.from(saved);
    }

    private GradeRoundingOverviewResponse overview(Long subjectId, Integer year) {
        int cycleYear = year == null ? ApplicationTime.now().getYear() : year;
        GradeRoundingInForce inForce = resolver.inForce(subjectId, cycleYear);
        List<GradeRoundingSetting> own = subjectId == null
                ? repository.findBySubjectIdIsNullOrderByEffectiveFromYear()
                : repository.findBySubjectIdOrderByEffectiveFromYear(subjectId);
        List<GradeRoundingSettingResponse> settings = own.stream().map(GradeRoundingSettingResponse::from).toList();
        return new GradeRoundingOverviewResponse(GradeRoundingInForceResponse.of(cycleYear, inForce), settings);
    }

    private void recordAudit(Long subjectId, int effectiveFromYear, String before, String after) {
        boolean ofSubject = subjectId != null;
        AuditEntityType entityType = ofSubject ? AuditEntityType.SUBJECT : AuditEntityType.INSTITUTE_SETTING;
        Long entityId = ofSubject ? subjectId : (long) effectiveFromYear;
        String scoped = "effectiveFromYear=" + effectiveFromYear + ", ";
        String beforeValue = before.isEmpty() ? null : scoped + before;
        auditTrail.record(new AuditRecord(AuditAction.GRADE_ROUNDING_CHANGED, entityType, entityId, beforeValue,
                scoped + after, null));
    }

    private String summarize(GradeRoundingRule rule) {
        return "courseworkMode=" + rule.courseworkMode() + ", finalMode=" + rule.finalMode()
                + ", finalDecimals=" + rule.finalDecimals();
    }
}
