package com.red_escuela.backend.shared.audit;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record AuditLogFilter(List<AuditAction> actions, List<AuditEntityType> entityTypes, Long entityId, Long actorPersonId,
                             List<String> actorRoles, LocalDate from, LocalDate to, List<Long> actorPersonIds,
                             String reason, String searchText, List<Long> searchActorPersonIds) {

    public AuditLogFilter(List<AuditAction> actions, List<AuditEntityType> entityTypes, Long entityId, Long actorPersonId,
                          List<String> actorRoles, LocalDate from, LocalDate to) {
        this(actions, entityTypes, entityId, actorPersonId, actorRoles, from, to, null, null, null, null);
    }

    public AuditLogFilter {
        actions = actions == null ? List.of() : actions.stream().filter(Objects::nonNull).distinct().toList();
        entityTypes = entityTypes == null ? List.of() : entityTypes.stream().filter(Objects::nonNull).distinct().toList();
        actorRoles = actorRoles == null ? List.of() : actorRoles.stream().filter(role -> role != null && !role.isBlank())
                .map(String::trim).distinct().toList();
        reason = reason == null || reason.isBlank() ? null : reason.trim();
        searchText = searchText == null || searchText.isBlank() ? null : searchText.trim();
        searchActorPersonIds = searchActorPersonIds == null ? List.of() : searchActorPersonIds;
    }

    public AuditLogFilter restrictedToActors(List<Long> personIds) {
        return new AuditLogFilter(actions, entityTypes, entityId, actorPersonId, actorRoles, from, to, personIds, reason, searchText, searchActorPersonIds);
    }

    public AuditLogFilter containingReason(String text) {
        return new AuditLogFilter(actions, entityTypes, entityId, actorPersonId, actorRoles, from, to, actorPersonIds, text, searchText, searchActorPersonIds);
    }

    public AuditLogFilter searchingFor(String text, List<Long> matchingActorPersonIds) {
        return new AuditLogFilter(actions, entityTypes, entityId, actorPersonId, actorRoles, from, to, actorPersonIds, reason, text, matchingActorPersonIds);
    }

    public static AuditLogFilter none() {
        return new AuditLogFilter(null, null, null, null, null, null, null);
    }
}
