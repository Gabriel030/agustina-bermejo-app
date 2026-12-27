package com.red_escuela.backend.shared.audit;

import com.red_escuela.backend.shared.exception.RequestFieldOutOfRangeException;
import org.springframework.data.domain.Sort;

import java.util.Set;

public final class AuditLogSort {

    public static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("occurredAt"), Sort.Order.desc("id"));

    private static final Set<String> SORTABLE_FIELDS = Set.of("occurredAt", "actorRole", "action", "entityType", "entityId", "reason");

    private AuditLogSort() {
    }

    public static Sort parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return NEWEST_FIRST;
        }
        String[] parts = raw.split(",", 2);
        String field = parts[0].trim();
        if (!SORTABLE_FIELDS.contains(field)) {
            throw new RequestFieldOutOfRangeException("El campo sort admite: " + String.join(", ", SORTABLE_FIELDS.stream().sorted().toList()));
        }
        boolean descending = parts.length > 1 && "desc".equalsIgnoreCase(parts[1].trim());
        Sort.Order order = descending ? Sort.Order.desc(field) : Sort.Order.asc(field);
        return Sort.by(order, Sort.Order.desc("id"));
    }
}
