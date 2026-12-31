package com.red_escuela.backend.website.dto;

import com.red_escuela.backend.website.domain.CatalogOffering;
import com.red_escuela.backend.website.domain.CatalogOfferingType;
import com.red_escuela.backend.website.domain.PublicCatalog;
import java.time.Instant;
import java.util.List;

public record PublicCatalogResponse(int schemaVersion, Instant generatedAt, List<CatalogOfferingResponse> offerings) {

    public record CatalogOfferingResponse(CatalogOfferingType type, Long id, String name, String area,
                                          String teachingMode, String imageUrl) {

        static CatalogOfferingResponse of(CatalogOffering offering) {
            return new CatalogOfferingResponse(offering.type(), offering.id(), offering.name(), offering.area(),
                    offering.teachingMode(), offering.imageUrl());
        }
    }

    public static PublicCatalogResponse of(PublicCatalog catalog) {
        return new PublicCatalogResponse(catalog.schemaVersion(), catalog.generatedAt(),
                catalog.offerings().stream().map(CatalogOfferingResponse::of).toList());
    }
}
