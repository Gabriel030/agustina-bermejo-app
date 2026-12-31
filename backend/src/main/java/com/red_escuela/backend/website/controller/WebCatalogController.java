package com.red_escuela.backend.website.controller;

import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.website.domain.PublicCatalog;
import com.red_escuela.backend.website.dto.PublicCatalogResponse;
import com.red_escuela.backend.website.usecase.BuildPublicCatalogUseCase;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequiresModule(RequiresModule.WEBSITE)
@RestController
@RequestMapping("/integrations/web/v1")
public class WebCatalogController {

    private final BuildPublicCatalogUseCase buildPublicCatalogUseCase;

    public WebCatalogController(BuildPublicCatalogUseCase buildPublicCatalogUseCase) {
        this.buildPublicCatalogUseCase = buildPublicCatalogUseCase;
    }

    @GetMapping("/catalog")
    public ResponseEntity<PublicCatalogResponse> findPublicCatalog() {
        PublicCatalog catalog = buildPublicCatalogUseCase.buildPublicCatalog();
        return ResponseEntity.ok()
                .eTag(catalog.contentFingerprint())
                .body(PublicCatalogResponse.of(catalog));
    }
}
