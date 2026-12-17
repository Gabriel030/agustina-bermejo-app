package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.entity.ContactType;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public record ProspectContactGridFilter(
        String search,
        String prospectName,
        String note,
        Set<ContactType> types,
        Set<Long> authorPersonIds,
        boolean systemAuthored,
        LocalDate createdFrom,
        LocalDate createdTo) {

    public enum Column {
        TYPE,
        AUTHOR
    }

    public static ProspectContactGridFilter of(String search, String prospectName, String note, List<ContactType> types,
                                               List<Long> authorPersonIds, Boolean systemAuthored, LocalDate createdFrom,
                                               LocalDate createdTo) {
        return new ProspectContactGridFilter(search, prospectName, note, merged(types), merged(authorPersonIds),
                Boolean.TRUE.equals(systemAuthored), createdFrom, createdTo);
    }

    private static <T> Set<T> merged(List<T> values) {
        Set<T> merged = new LinkedHashSet<>();
        if (values != null) {
            merged.addAll(values);
        }
        return Set.copyOf(merged);
    }

    public static ProspectContactGridFilter none() {
        return new ProspectContactGridFilter(null, null, null, Set.of(), Set.of(), false, null, null);
    }

    public ProspectContactGridFilter without(Column column) {
        return switch (column) {
            case TYPE -> new ProspectContactGridFilter(search, prospectName, note, Set.of(), authorPersonIds, systemAuthored,
                    createdFrom, createdTo);
            case AUTHOR -> new ProspectContactGridFilter(search, prospectName, note, types, Set.of(), false, createdFrom,
                    createdTo);
        };
    }
}
