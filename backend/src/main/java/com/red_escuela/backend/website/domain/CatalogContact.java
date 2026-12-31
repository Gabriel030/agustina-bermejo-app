package com.red_escuela.backend.website.domain;

import java.util.List;

public record CatalogContact(String address, String phone, String email, String whatsappNumber,
                             List<String> officeHours, List<CatalogSocialNetwork> social) {
}
