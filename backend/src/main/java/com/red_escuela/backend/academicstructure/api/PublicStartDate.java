package com.red_escuela.backend.academicstructure.api;

import java.time.LocalDate;

public record PublicStartDate(LocalDate date, LocalDate endDate, String schedule) {
}
