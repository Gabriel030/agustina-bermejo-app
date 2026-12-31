package com.red_escuela.backend.website.usecase;

import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.website.domain.PublicCatalog;
import com.red_escuela.backend.website.service.PublicCatalogAssembler;

@UseCase
public class BuildPublicCatalogService implements BuildPublicCatalogUseCase {

    private final PublicCatalogAssembler publicCatalogAssembler;

    public BuildPublicCatalogService(PublicCatalogAssembler publicCatalogAssembler) {
        this.publicCatalogAssembler = publicCatalogAssembler;
    }

    @Override
    public PublicCatalog buildPublicCatalog() {
        return publicCatalogAssembler.assemblePublicCatalog();
    }
}
