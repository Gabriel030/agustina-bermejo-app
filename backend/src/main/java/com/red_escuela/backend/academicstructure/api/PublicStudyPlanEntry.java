package com.red_escuela.backend.academicstructure.api;

import java.util.List;

public record PublicStudyPlanEntry(Integer year, Integer term, String subject, Integer hours, List<String> requires) {
}
