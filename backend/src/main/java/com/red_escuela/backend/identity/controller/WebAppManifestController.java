package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.identity.dto.WebAppManifestResponse;
import com.red_escuela.backend.identity.usecase.institution.ReadWebAppManifestUseCase;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
public class WebAppManifestController {

    private static final MediaType MANIFEST_MEDIA_TYPE = MediaType.parseMediaType("application/manifest+json");

    private final ReadWebAppManifestUseCase readWebAppManifest;

    public WebAppManifestController(ReadWebAppManifestUseCase readWebAppManifest) {
        this.readWebAppManifest = readWebAppManifest;
    }

    @GetMapping("/institution/manifest.webmanifest")
    public ResponseEntity<WebAppManifestResponse> manifest() {
        return ResponseEntity.ok()
                .contentType(MANIFEST_MEDIA_TYPE)
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic().mustRevalidate())
                .body(readWebAppManifest.read());
    }
}
