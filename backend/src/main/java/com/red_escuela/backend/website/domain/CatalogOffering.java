package com.red_escuela.backend.website.domain;

import java.util.List;

public record CatalogOffering(CatalogOfferingType type, Long id, String name, String area, String teachingMode,
                              String imageUrl, String awardedTitle, String requirements, CatalogDuration duration,
                              CatalogPrice price, CatalogAvailability availability,
                              List<CatalogStartDate> startDates, List<CatalogStudyPlanEntry> studyPlan) {
}
