package com.red_escuela.backend.website.domain;

import java.util.List;

public record CatalogStudyPlanEntry(Integer year, Integer term, String subject, Integer hours, List<String> requires) {
}
