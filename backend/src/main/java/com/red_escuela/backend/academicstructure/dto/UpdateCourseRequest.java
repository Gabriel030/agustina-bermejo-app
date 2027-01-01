package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.CatalogArea;
import com.red_escuela.backend.academicstructure.entity.TeachingMode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.lang.Nullable;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.validation.NonNegativeMoney;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record UpdateCourseRequest(
        String name, String schedule, @Positive Integer capacity, @Nullable @NonNegativeMoney @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Money price,
        @Positive Integer durationMonths, TeachingMode teachingMode,
        LocalDateTime registrationStart, LocalDateTime registrationEnd,
        @Nullable @Positive(message = "La carga horaria debe ser mayor a cero") Integer durationHours,
        @Nullable CatalogArea area,
        @Nullable @Size(max = 200) @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) String awardedTitle,
        @Nullable @Size(max = 5000) @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) String audienceAndOutcomes,
        @Nullable @Size(max = 5000) @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) String admissionRequirements,
        @Nullable @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate priceEffectiveFrom) {

    public UpdateCourseRequest(String name, String schedule, Integer capacity, Money price, Integer durationMonths,
                               TeachingMode teachingMode, LocalDateTime registrationStart,
                               LocalDateTime registrationEnd, Integer durationHours, CatalogArea area,
                               String awardedTitle, String audienceAndOutcomes, String admissionRequirements) {
        this(name, schedule, capacity, price, durationMonths, teachingMode, registrationStart, registrationEnd,
                durationHours, area, awardedTitle, audienceAndOutcomes, admissionRequirements, null);
    }

    public UpdateCourseRequest(String name, String schedule, Integer capacity, Money price, Integer durationMonths,
                               TeachingMode teachingMode, LocalDateTime registrationStart,
                               LocalDateTime registrationEnd, Integer durationHours, CatalogArea area) {
        this(name, schedule, capacity, price, durationMonths, teachingMode, registrationStart, registrationEnd,
                durationHours, area, null, null, null, null);
    }

    public UpdateCourseRequest(String name, String schedule, Integer capacity, Money price, Integer durationMonths,
                               TeachingMode teachingMode, LocalDateTime registrationStart,
                               LocalDateTime registrationEnd, Integer durationHours) {
        this(name, schedule, capacity, price, durationMonths, teachingMode, registrationStart, registrationEnd,
                durationHours, null);
    }

    public UpdateCourseRequest(String name, String schedule, Integer capacity, Money price, Integer durationMonths,
                               TeachingMode teachingMode, LocalDateTime registrationStart,
                               LocalDateTime registrationEnd) {
        this(name, schedule, capacity, price, durationMonths, teachingMode, registrationStart, registrationEnd, null, null);
    }
}
