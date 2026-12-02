package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;
import com.red_escuela.backend.shared.exception.ReportsErrorDetails;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CourseCycleNotReadyException extends ConflictException implements ReportsErrorDetails {
    private final List<String> missingItems;
    private final List<String> reasons;
    private final List<CycleSectionWithoutPreceptor> sections;

    public CourseCycleNotReadyException(Long cycleId, List<String> missingItems, List<String> reasons,
                                      List<CycleSectionWithoutPreceptor> sections) {
        super("El ciclo " + cycleId + " no se puede aprobar: faltan " + missingItems);
        this.missingItems = List.copyOf(missingItems);
        this.reasons = List.copyOf(reasons);
        this.sections = List.copyOf(sections);
    }

    @Override
    public Map<String, Object> details() {
        Map<String, Object> details = new LinkedHashMap<>();
        if (missingItems != null) {
            details.put("missingItems", missingItems);
        }
        if (reasons != null) {
            details.put("reasons", reasons);
        }
        if (sections != null) {
            details.put("sections", sections.stream()
                    .map(section -> Map.of("id", section.id(), "name", section.name()))
                    .toList());
        }
        return details;
    }
}
