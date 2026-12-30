package com.red_escuela.backend.website.domain;

public record CatalogOffering(CatalogOfferingType type, Long id, String name, String area, String teachingMode,
                              String imageUrl) {
}
