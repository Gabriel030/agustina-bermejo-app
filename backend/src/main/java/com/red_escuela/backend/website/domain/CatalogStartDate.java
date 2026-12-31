package com.red_escuela.backend.website.domain;

import java.time.LocalDate;

public record CatalogStartDate(LocalDate date, LocalDate endDate, String schedule) {
}
