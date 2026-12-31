package com.red_escuela.backend.website.controller;

import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.website.domain.PublicCatalog;
import com.red_escuela.backend.website.dto.PublicCatalogResponse;
import com.red_escuela.backend.website.usecase.BuildPublicCatalogUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.WebRequest;

@RequiresModule(RequiresModule.WEBSITE)
@RestController
@RequestMapping("/integrations/web/v1")
public class WebCatalogController {

    private final BuildPublicCatalogUseCase buildPublicCatalogUseCase;

    public WebCatalogController(BuildPublicCatalogUseCase buildPublicCatalogUseCase) {
        this.buildPublicCatalogUseCase = buildPublicCatalogUseCase;
    }

    @GetMapping("/catalog")
    public PublicCatalogResponse findPublicCatalog(WebRequest request) {
        PublicCatalog catalog = buildPublicCatalogUseCase.buildPublicCatalog();
        if (request.checkNotModified(catalog.contentFingerprint())) {
            return null;
        }
        return PublicCatalogResponse.of(catalog);
    }
}
