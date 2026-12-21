package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.identity.domain.BrandedImage;
import com.red_escuela.backend.identity.domain.BrandingKind;
import com.red_escuela.backend.identity.dto.BrandingSummaryResponse;
import com.red_escuela.backend.identity.exception.InvalidBrandingImageException;
import com.red_escuela.backend.identity.usecase.institution.ReadBrandingUseCase;
import com.red_escuela.backend.identity.usecase.institution.RemoveBrandingUseCase;
import com.red_escuela.backend.identity.usecase.institution.UploadBrandingUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;

@RestController
@RequestMapping("/institution/branding")
public class InstitutionBrandingController {

    private static final String MANAGE_BRANDING = "identity.manage_branding";

    private final ReadBrandingUseCase readBranding;
    private final UploadBrandingUseCase uploadBranding;
    private final RemoveBrandingUseCase removeBranding;

    public InstitutionBrandingController(ReadBrandingUseCase readBranding, UploadBrandingUseCase uploadBranding, RemoveBrandingUseCase removeBranding) {
        this.readBranding = readBranding;
        this.uploadBranding = uploadBranding;
        this.removeBranding = removeBranding;
    }

    @GetMapping
    public BrandingSummaryResponse summary() {
        return readBranding.summary();
    }

    @GetMapping("/{kind}")
    public ResponseEntity<byte[]> image(@PathVariable BrandingKind kind, @RequestParam(required = false) Integer size) {
        BrandedImage image = readBranding.read(kind, size);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePublic())
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Security-Policy", "default-src 'none'; style-src 'unsafe-inline'; sandbox")
                .body(image.content());
    }

    @PutMapping(value = "/{kind}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RequiresPermission(code = MANAGE_BRANDING)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void upload(@PathVariable BrandingKind kind, @RequestParam("file") MultipartFile file) {
        try {
            uploadBranding.upload(kind, file.getBytes());
        } catch (IOException failure) {
            throw new InvalidBrandingImageException("No pudimos leer el archivo.");
        }
    }

    @DeleteMapping("/{kind}")
    @RequiresPermission(code = MANAGE_BRANDING)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable BrandingKind kind) {
        removeBranding.remove(kind);
    }
}
