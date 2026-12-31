package com.red_escuela.backend.website.domain;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record CatalogContact(@Schema(nullable = true) String address, @Schema(nullable = true) String phone, @Schema(nullable = true) String email, @Schema(nullable = true) String whatsappNumber,
                             List<String> officeHours, List<CatalogSocialNetwork> social) {
}
