package com.red_escuela.backend.crm.collection.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public record CollectionCaseFilter(String query, Set<CollectionPromiseState> promises, Set<Long> assigneeIds, boolean unassigned,
                                   Set<LastContactBucket> lastContact, Set<NextTaskBucket> nextTask, Integer daysFrom,
                                   Integer daysTo) {

    public static CollectionCaseFilter of(String query, List<CollectionPromiseState> promises, List<Long> assigneeIds,
                                          Boolean unassigned, List<LastContactBucket> lastContact,
                                          List<NextTaskBucket> nextTask, Integer daysFrom, Integer daysTo) {
        return new CollectionCaseFilter(query == null || query.isBlank() ? null : query.strip().toLowerCase(),
                promises == null ? Set.of() : Set.copyOf(promises), assigneeIds == null ? Set.of() : Set.copyOf(assigneeIds),
                Boolean.TRUE.equals(unassigned), lastContact == null ? Set.of() : Set.copyOf(lastContact),
                nextTask == null ? Set.of() : Set.copyOf(nextTask), daysFrom, daysTo);
    }

    public boolean accepts(CollectionCaseRow row, LocalDate today, CollectionColumn ignored) {
        return matchesQuery(row) && matchesDays(row)
                && (ignored == CollectionColumn.PROMISE || promises.isEmpty() || promises.contains(row.promiseState()))
                && (ignored == CollectionColumn.ASSIGNEE || matchesAssignee(row))
                && (ignored == CollectionColumn.LAST_CONTACT || lastContact.isEmpty() || lastContact.contains(row.lastContactBucket(today)))
                && (ignored == CollectionColumn.NEXT_TASK || nextTask.isEmpty() || nextTask.contains(row.nextTaskBucket(today)));
    }

    private boolean matchesQuery(CollectionCaseRow row) {
        return query == null || row.studentName().toLowerCase().contains(query) || row.dni().toLowerCase().contains(query);
    }

    private boolean matchesDays(CollectionCaseRow row) {
        return (daysFrom == null || row.oldestDaysOverdue() >= daysFrom) && (daysTo == null || row.oldestDaysOverdue() <= daysTo);
    }

    private boolean matchesAssignee(CollectionCaseRow row) {
        if (assigneeIds.isEmpty() && !unassigned) {
            return true;
        }
        return row.assigneePersonId() == null ? unassigned : assigneeIds.contains(row.assigneePersonId());
    }
}
