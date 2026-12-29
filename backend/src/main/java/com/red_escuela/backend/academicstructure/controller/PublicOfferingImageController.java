package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.usecase.offeringimage.ReadOfferingImageUseCase;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.time.Duration;

@RestController
@RequestMapping("/public/offering-images")
public class PublicOfferingImageController {

    private final ReadOfferingImageUseCase readOfferingImage;

    public PublicOfferingImageController(ReadOfferingImageUseCase readOfferingImage) {
        this.readOfferingImage = readOfferingImage;
    }

    @GetMapping("/{fileName:.+}")
    public ResponseEntity<byte[]> image(@PathVariable String fileName) {
        return readOfferingImage.readOfferingImage(fileName)
                .map(content -> ResponseEntity.ok()
                        .contentType(fileName.endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG)
                        .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic().immutable())
                        .header("X-Content-Type-Options", "nosniff")
                        .header("Content-Security-Policy", "default-src 'none'; sandbox")
                        .header("Cross-Origin-Resource-Policy", "cross-origin")
                        .body(content))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
