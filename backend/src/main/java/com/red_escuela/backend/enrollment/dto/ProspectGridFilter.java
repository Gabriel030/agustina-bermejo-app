package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.entity.ProspectSource;
import com.red_escuela.backend.enrollment.entity.ProspectStage;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public record ProspectGridFilter(
        String search,
        String name,
        String email,
        Set<ProspectStage> stages,
        Set<ProspectSource> sources,
        boolean withoutSource,
        Set<Long> assignedPersonIds,
        boolean unassigned,
        Set<ProspectLastContactBucket> lastContact,
        LocalDate registeredFrom,
        LocalDate registeredTo) {

    public enum Column {
        STAGE,
        SOURCE,
        ASSIGNEE,
        LAST_CONTACT
    }

    public static ProspectGridFilter of(String search, String name, String email, ProspectStage stage,
                                        List<ProspectStage> stages, ProspectSource source, List<ProspectSource> sources,
                                        Boolean withoutSource, Long assignedPersonId, List<Long> assignedPersonIds,
                                        Boolean unassigned, List<ProspectLastContactBucket> lastContact,
                                        LocalDate registeredFrom, LocalDate registeredTo) {
        return new ProspectGridFilter(search, name, email, merged(stages, stage), merged(sources, source),
                Boolean.TRUE.equals(withoutSource), merged(assignedPersonIds, assignedPersonId),
                Boolean.TRUE.equals(unassigned), merged(lastContact, null), registeredFrom, registeredTo);
    }

    private static <T> Set<T> merged(List<T> values, T single) {
        Set<T> merged = new LinkedHashSet<>();
        if (values != null) {
            merged.addAll(values);
        }
        if (single != null) {
            merged.add(single);
        }
        return Set.copyOf(merged);
    }

    public static ProspectGridFilter none() {
        return new ProspectGridFilter(null, null, null, Set.of(), Set.of(), false, Set.of(), false, Set.of(), null, null);
    }

    public ProspectGridFilter without(Column column) {
        return switch (column) {
            case STAGE -> new ProspectGridFilter(search, name, email, Set.of(), sources, withoutSource, assignedPersonIds,
                    unassigned, lastContact, registeredFrom, registeredTo);
            case SOURCE -> new ProspectGridFilter(search, name, email, stages, Set.of(), false, assignedPersonIds,
                    unassigned, lastContact, registeredFrom, registeredTo);
            case ASSIGNEE -> new ProspectGridFilter(search, name, email, stages, sources, withoutSource, Set.of(), false,
                    lastContact, registeredFrom, registeredTo);
            case LAST_CONTACT -> new ProspectGridFilter(search, name, email, stages, sources, withoutSource,
                    assignedPersonIds, unassigned, Set.of(), registeredFrom, registeredTo);
        };
    }
}
