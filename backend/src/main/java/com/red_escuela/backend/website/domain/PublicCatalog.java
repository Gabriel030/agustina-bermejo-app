package com.red_escuela.backend.website.domain;

import java.time.Instant;
import java.util.List;

public record PublicCatalog(int schemaVersion, Instant generatedAt, List<CatalogOffering> offerings) {
}
