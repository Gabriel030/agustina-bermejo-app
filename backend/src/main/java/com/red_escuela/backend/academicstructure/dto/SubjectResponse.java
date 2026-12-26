package com.red_escuela.backend.academicstructure.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.Syllabus;
import com.red_escuela.backend.shared.module.DebtBlockOverride;

import java.util.List;
import java.util.Optional;

public record SubjectResponse(
        Long id, String code, String name, @Schema(nullable = true) String description,
        Integer weeklyHours, @Schema(nullable = true) Integer weeklyHoursLab, String gradeMode,
        Integer maxFinalExamAttempts, String status, @Schema(nullable = true) String rejectionReason,
        DebtBlockSettingResponse enrollmentDebtBlock, DebtBlockSettingResponse finalDebtBlock,
        @Schema(nullable = true) Long evaluationSchemeId, @Schema(nullable = true) String periodType,
        String gradePublicationCircuit,
        @Schema(nullable = true) Integer regularityValidityYears, boolean lateExamAllowed,
        boolean excludedFromGraduation, boolean excludedFromAverage, boolean freeExamAllowed,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) List<String> programNames,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long activeSectionCount,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long gradingRuleSetId,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) SyllabusVersionResponse syllabus) {

    public SubjectResponse(Long id, String code, String name, String description, Integer weeklyHours, Integer weeklyHoursLab, String gradeMode,
                           Integer maxFinalExamAttempts, String status, String rejectionReason,
                           DebtBlockSettingResponse enrollmentDebtBlock, DebtBlockSettingResponse finalDebtBlock) {
        this(id, code, name, description, weeklyHours, weeklyHoursLab, gradeMode, maxFinalExamAttempts, status, rejectionReason,
                enrollmentDebtBlock, finalDebtBlock, null, null, "DIRECT", null, true, false, false, false, null, null, null, null);
    }

    public SubjectResponse(Long id, String code, String name, String description, Integer weeklyHours, Integer weeklyHoursLab, String gradeMode,
                           Integer maxFinalExamAttempts, String status, String rejectionReason) {
        this(id, code, name, description, weeklyHours, weeklyHoursLab, gradeMode, maxFinalExamAttempts, status, rejectionReason,
                DebtBlockSettingResponse.from(DebtBlockOverride.GENERAL),
                DebtBlockSettingResponse.from(DebtBlockOverride.GENERAL));
    }

    public static SubjectResponse from(Subject subject) {
        return new SubjectResponse(
                subject.getId(), subject.getCode(), subject.getName(), subject.getDescription(),
                subject.getWeeklyHours(), subject.getWeeklyHoursLab(),
                subject.getGradeMode() == null ? null : subject.getGradeMode().name(),
                subject.getMaxFinalExamAttempts(),
                subject.getStatus() == null ? null : subject.getStatus().name(),
                subject.getRejectionReason(),
                DebtBlockSettingResponse.from(subject.enrollmentDebtBlock()), DebtBlockSettingResponse.from(subject.finalDebtBlock()),
                subject.getEvaluationSchemeId(),
                subject.getPeriodType() == null ? null : subject.getPeriodType().name(),
                subject.getGradePublicationCircuit().name(), subject.getRegularityValidityYears(), subject.isLateExamAllowed(),
                subject.isExcludedFromGraduation(), subject.isExcludedFromAverage(), subject.isFreeExamAllowed(), null, null,
                subject.getGradingRuleSetId(), null);
    }

    public SubjectResponse withUsage(List<String> programNames, long activeSectionCount) {
        return new SubjectResponse(id, code, name, description, weeklyHours, weeklyHoursLab, gradeMode, maxFinalExamAttempts, status,
                rejectionReason, enrollmentDebtBlock, finalDebtBlock, evaluationSchemeId, periodType, gradePublicationCircuit,
                regularityValidityYears, lateExamAllowed, excludedFromGraduation, excludedFromAverage, freeExamAllowed, programNames, activeSectionCount, gradingRuleSetId, syllabus);
    }

    public static SubjectResponse fromDetail(Subject subject) {
        SyllabusVersionResponse current = Optional.ofNullable(subject.getSyllabus()).flatMap(Syllabus::currentVersion)
                .map(SyllabusVersionResponse::from).orElse(null);
        return from(subject).withSyllabus(current);
    }

    public SubjectResponse withSyllabus(SyllabusVersionResponse syllabus) {
        return new SubjectResponse(id, code, name, description, weeklyHours, weeklyHoursLab, gradeMode, maxFinalExamAttempts, status,
                rejectionReason, enrollmentDebtBlock, finalDebtBlock, evaluationSchemeId, periodType, gradePublicationCircuit,
                regularityValidityYears, lateExamAllowed, excludedFromGraduation, excludedFromAverage, freeExamAllowed, programNames, activeSectionCount, gradingRuleSetId, syllabus);
    }
}
