package com.red_escuela.backend.academicstructure.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.academicstructure.entity.GradeMode;
import com.red_escuela.backend.academicstructure.entity.SubjectPeriodType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record UpdateSubjectRequest(
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) String name, @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) String description,
        @PositiveOrZero @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer weeklyHours, @PositiveOrZero @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer weeklyHoursLab,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) GradeMode gradeMode, @Positive @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer maxFinalExamAttempts,
        @Size(min = 1, max = 4) @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) String code,
        @Valid @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) DebtBlockSettingRequest enrollmentDebtBlock,
        @Valid @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) DebtBlockSettingRequest finalDebtBlock,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long evaluationSchemeId,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) SubjectPeriodType periodType,
        @PositiveOrZero @Max(20) @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer regularityValidityYears,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean lateExamAllowed,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean excludedFromGraduation,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean excludedFromAverage,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean freeExamAllowed) {

    public UpdateSubjectRequest(String name, String description, Integer weeklyHours, Integer weeklyHoursLab, GradeMode gradeMode,
                                Integer maxFinalExamAttempts, String code, DebtBlockSettingRequest enrollmentDebtBlock, DebtBlockSettingRequest finalDebtBlock,
                                Long evaluationSchemeId, SubjectPeriodType periodType, Integer regularityValidityYears, Boolean lateExamAllowed) {
        this(name, description, weeklyHours, weeklyHoursLab, gradeMode, maxFinalExamAttempts, code, enrollmentDebtBlock, finalDebtBlock,
                evaluationSchemeId, periodType, regularityValidityYears, lateExamAllowed, null, null, null);
    }

    public UpdateSubjectRequest(String name, String description, Integer weeklyHours, Integer weeklyHoursLab, GradeMode gradeMode,
                                Integer maxFinalExamAttempts, String code, DebtBlockSettingRequest enrollmentDebtBlock, DebtBlockSettingRequest finalDebtBlock) {
        this(name, description, weeklyHours, weeklyHoursLab, gradeMode, maxFinalExamAttempts, code, enrollmentDebtBlock, finalDebtBlock, null, null, null, null, null, null, null);
    }

    public UpdateSubjectRequest(String name, String description, Integer weeklyHours, Integer weeklyHoursLab, GradeMode gradeMode,
                                Integer maxFinalExamAttempts, String code) {
        this(name, description, weeklyHours, weeklyHoursLab, gradeMode, maxFinalExamAttempts, code, null, null, null, null, null, null, null, null, null);
    }
}
