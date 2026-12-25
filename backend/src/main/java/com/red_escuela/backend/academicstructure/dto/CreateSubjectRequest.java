package com.red_escuela.backend.academicstructure.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.academicstructure.entity.GradeMode;
import com.red_escuela.backend.academicstructure.entity.SubjectPeriodType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CreateSubjectRequest(
        @NotBlank String name,
        @NotBlank @Size(min = 1, max = 4) String code,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) String description,
        @PositiveOrZero @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer weeklyHours,
        @PositiveOrZero @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer weeklyHoursLab,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) GradeMode gradeMode,
        @Positive @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer maxFinalExamAttempts,
        @Valid @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) DebtBlockSettingRequest enrollmentDebtBlock,
        @Valid @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) DebtBlockSettingRequest finalDebtBlock,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long evaluationSchemeId,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) SubjectPeriodType periodType,
        @PositiveOrZero @Max(20) @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer regularityValidityYears,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean lateExamAllowed,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean excludedFromGraduation,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean excludedFromAverage,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean freeExamAllowed) {

    public CreateSubjectRequest(String name, String code, String description, Integer weeklyHours, Integer weeklyHoursLab, GradeMode gradeMode,
                                Integer maxFinalExamAttempts, DebtBlockSettingRequest enrollmentDebtBlock, DebtBlockSettingRequest finalDebtBlock,
                                Long evaluationSchemeId, SubjectPeriodType periodType, Integer regularityValidityYears, Boolean lateExamAllowed) {
        this(name, code, description, weeklyHours, weeklyHoursLab, gradeMode, maxFinalExamAttempts, enrollmentDebtBlock, finalDebtBlock,
                evaluationSchemeId, periodType, regularityValidityYears, lateExamAllowed, null, null, null);
    }

    public CreateSubjectRequest(String name, String code, String description, Integer weeklyHours, Integer weeklyHoursLab, GradeMode gradeMode,
                                Integer maxFinalExamAttempts, DebtBlockSettingRequest enrollmentDebtBlock, DebtBlockSettingRequest finalDebtBlock) {
        this(name, code, description, weeklyHours, weeklyHoursLab, gradeMode, maxFinalExamAttempts, enrollmentDebtBlock, finalDebtBlock, null, null, null, null, null, null, null);
    }

    public CreateSubjectRequest(String name, String code, String description, Integer weeklyHours, Integer weeklyHoursLab, GradeMode gradeMode,
                                Integer maxFinalExamAttempts) {
        this(name, code, description, weeklyHours, weeklyHoursLab, gradeMode, maxFinalExamAttempts, null, null, null, null, null, null, null, null, null);
    }
}
