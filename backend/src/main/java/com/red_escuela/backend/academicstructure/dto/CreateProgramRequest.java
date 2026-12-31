package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.CatalogArea;
import com.red_escuela.backend.academicstructure.entity.TeachingMode;
import com.red_escuela.backend.academicstructure.entity.ProgramLevel;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.lang.Nullable;

import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.validation.NonNegativeMoney;

import java.time.LocalDate;


public record CreateProgramRequest(
        @NotBlank String name,
        @NotNull Integer totalYears,
        @NonNegativeMoney Money price,
        @NonNegativeMoney Money enrollmentFeeAmount,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Min(0) Integer totalCreditsRequired,
        Integer totalHoursRequired,
        TeachingMode teachingMode,
        ProgramLevel level,
        String graduationProfile,
        String admissionRequirements,
        Currency currency,
        @Nullable CatalogArea area,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean usesCredits,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 200) String awardedTitle,
        @Nullable @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate priceEffectiveFrom) {

    public CreateProgramRequest(String name, Integer totalYears, Money price, Money enrollmentFeeAmount,
                                Integer totalCreditsRequired, Integer totalHoursRequired, TeachingMode teachingMode,
                                ProgramLevel level, String graduationProfile, String admissionRequirements,
                                Currency currency, CatalogArea area, Boolean usesCredits, String awardedTitle) {
        this(name, totalYears, price, enrollmentFeeAmount, totalCreditsRequired, totalHoursRequired, teachingMode,
                level, graduationProfile, admissionRequirements, currency, area, usesCredits, awardedTitle, null);
    }

    public CreateProgramRequest(String name, Integer totalYears, Money price, Money enrollmentFeeAmount,
                                Integer totalCreditsRequired, Integer totalHoursRequired, TeachingMode teachingMode,
                                ProgramLevel level, String graduationProfile, String admissionRequirements,
                                Currency currency) {
        this(name, totalYears, price, enrollmentFeeAmount, totalCreditsRequired, totalHoursRequired, teachingMode,
                level, graduationProfile, admissionRequirements, currency, null, null, null, null);
    }

    public CreateProgramRequest(String name, Integer totalYears, Money price, Money enrollmentFeeAmount,
                                Integer totalCreditsRequired, Integer totalHoursRequired, TeachingMode teachingMode,
                                ProgramLevel level, String graduationProfile, String admissionRequirements,
                                Currency currency, CatalogArea area) {
        this(name, totalYears, price, enrollmentFeeAmount, totalCreditsRequired, totalHoursRequired, teachingMode,
                level, graduationProfile, admissionRequirements, currency, area, null, null, null);
    }

    public CreateProgramRequest(String name, Integer totalYears, Money price, Money enrollmentFeeAmount,
                                Integer totalCreditsRequired, Integer totalHoursRequired, TeachingMode teachingMode,
                                ProgramLevel level, String graduationProfile, String admissionRequirements,
                                Currency currency, CatalogArea area, Boolean usesCredits) {
        this(name, totalYears, price, enrollmentFeeAmount, totalCreditsRequired, totalHoursRequired, teachingMode,
                level, graduationProfile, admissionRequirements, currency, area, usesCredits, null, null);
    }

    public boolean usesCreditsOrDefault() {
        return usesCredits == null || usesCredits;
    }

    public CreateProgramRequest(String name, Integer totalYears, Money price, Money enrollmentFeeAmount,
                                Integer totalCreditsRequired, Integer totalHoursRequired, TeachingMode teachingMode,
                                ProgramLevel level, String graduationProfile, String admissionRequirements) {
        this(name, totalYears, price, enrollmentFeeAmount, totalCreditsRequired, totalHoursRequired, teachingMode,
                level, graduationProfile, admissionRequirements, null, null, null, null, null);
    }
}
