package com.red_escuela.backend.website.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.website.domain.CatalogAvailability;
import com.red_escuela.backend.website.domain.CatalogDuration;
import com.red_escuela.backend.website.domain.CatalogOffering;
import com.red_escuela.backend.website.domain.CatalogOfferingType;
import com.red_escuela.backend.website.domain.CatalogPrice;
import com.red_escuela.backend.website.domain.CatalogSite;
import com.red_escuela.backend.website.domain.CatalogStartDate;
import com.red_escuela.backend.website.domain.CatalogStudyPlanEntry;
import com.red_escuela.backend.website.domain.PublicCatalog;

import java.time.Instant;
import java.util.List;

public record PublicCatalogResponse(int schemaVersion, Instant generatedAt, @Schema(nullable = true) CatalogSite site,
                                    List<CatalogOfferingResponse> offerings) {

    public record CatalogOfferingResponse(CatalogOfferingType type, Long id, String name, @Schema(nullable = true) String area,
                                          @Schema(nullable = true) String teachingMode, @Schema(nullable = true) String imageUrl, @Schema(nullable = true) String awardedTitle,
                                          @Schema(nullable = true) String requirements, CatalogDuration duration, @Schema(nullable = true) CatalogPrice price,
                                          @Schema(nullable = true) CatalogAvailability availability, List<CatalogStartDate> startDates,
                                          List<CatalogStudyPlanEntry> studyPlan) {

        static CatalogOfferingResponse of(CatalogOffering offering) {
            return new CatalogOfferingResponse(offering.type(), offering.id(), offering.name(), offering.area(),
                    offering.teachingMode(), offering.imageUrl(), offering.awardedTitle(), offering.requirements(),
                    offering.duration(), offering.price(), offering.availability(), offering.startDates(),
                    offering.studyPlan());
        }
    }

    public static PublicCatalogResponse of(PublicCatalog catalog) {
        return new PublicCatalogResponse(catalog.schemaVersion(), catalog.generatedAt(), catalog.site(),
                catalog.offerings().stream().map(CatalogOfferingResponse::of).toList());
    }
}
