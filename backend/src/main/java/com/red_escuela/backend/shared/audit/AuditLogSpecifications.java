package com.red_escuela.backend.shared.audit;

import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class AuditLogSpecifications {

    private static final char ESCAPE = '\\';

    private AuditLogSpecifications() {
    }

    private static jakarta.persistence.criteria.Predicate searchPredicate(AuditLogFilter filter, jakarta.persistence.criteria.Root<AuditLogEntry> root,
                                                                          jakarta.persistence.criteria.CriteriaBuilder builder) {
        String pattern = contains(filter.searchText());
        List<jakarta.persistence.criteria.Predicate> alternatives = new ArrayList<>();
        alternatives.add(builder.like(builder.lower(root.get("reason")), pattern, ESCAPE));
        alternatives.add(builder.like(builder.lower(root.get("action").as(String.class)), pattern, ESCAPE));
        if (!filter.searchActorPersonIds().isEmpty()) {
            alternatives.add(root.get("actorPersonId").in(filter.searchActorPersonIds()));
        }
        return builder.or(alternatives.toArray(new jakarta.persistence.criteria.Predicate[0]));
    }

    private static String contains(String text) {
        String escaped = text.toLowerCase(java.util.Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }

    public static Specification<AuditLogEntry> matching(AuditLogFilter filter) {
        return (root, query, builder) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            if (!filter.actions().isEmpty()) {
                predicates.add(root.get("action").in(filter.actions()));
            }
            if (filter.entityType() != null) {
                predicates.add(builder.equal(root.get("entityType"), filter.entityType()));
            }
            if (filter.entityId() != null) {
                predicates.add(builder.equal(root.get("entityId"), filter.entityId()));
            }
            if (filter.actorPersonId() != null) {
                predicates.add(builder.equal(root.get("actorPersonId"), filter.actorPersonId()));
            }
            if (filter.actorPersonIds() != null) {
                predicates.add(filter.actorPersonIds().isEmpty()
                        ? builder.disjunction()
                        : root.get("actorPersonId").in(filter.actorPersonIds()));
            }
            if (!filter.actorRoles().isEmpty()) {
                predicates.add(root.get("actorRole").in(filter.actorRoles()));
            }
            if (filter.from() != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("occurredAt"), filter.from().atStartOfDay()));
            }
            if (filter.to() != null) {
                predicates.add(builder.lessThan(root.get("occurredAt"), filter.to().plusDays(1).atStartOfDay()));
            }
            if (filter.reason() != null) {
                predicates.add(builder.like(builder.lower(root.get("reason")), contains(filter.reason()), ESCAPE));
            }
            if (filter.searchText() != null) {
                predicates.add(searchPredicate(filter, root, builder));
            }
            return builder.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }
}
