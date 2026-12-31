package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.shared.domain.Money;

import java.util.List;

public record PublicOffering(Long id, String name, String area, String teachingMode, String imagePath,
                             String awardedTitle, String requirements, Integer durationMonths, Integer totalHours,
                             Money tuition, Money enrollmentFee, Boolean admissionOpen,
                             List<PublicStartDate> startDates, List<PublicStudyPlanEntry> studyPlan) {
}
