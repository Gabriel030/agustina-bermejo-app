package com.red_escuela.backend.feedback.domain;

import com.red_escuela.backend.platform.model.InstituteReference;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class PlatformFeedbackInstitutes {

    private final Map<Long, InstituteReference> institutesById;

    private PlatformFeedbackInstitutes(Map<Long, InstituteReference> institutesById) {
        this.institutesById = institutesById;
    }

    public static PlatformFeedbackInstitutes of(List<InstituteReference> institutes) {
        return new PlatformFeedbackInstitutes(institutes.stream().collect(Collectors.toMap(InstituteReference::id, Function.identity())));
    }

    public String nameOf(Long instituteId) {
        InstituteReference institute = institutesById.get(instituteId);
        return institute == null ? "Instituto " + instituteId : institute.name();
    }

    public String environmentOf(Long instituteId) {
        InstituteReference institute = institutesById.get(instituteId);
        return institute == null ? null : institute.environment();
    }

    public Set<Long> idsInEnvironment(String environment) {
        String wanted = environment.strip().toUpperCase(Locale.ROOT);
        return institutesById.values().stream()
                .filter(institute -> institute.environment().equals(wanted))
                .map(InstituteReference::id)
                .collect(Collectors.toSet());
    }
}
