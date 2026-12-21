package com.red_escuela.backend.crm.collection.dto;

import jakarta.validation.constraints.NotNull;

public record ReassignCollectionCaseRequest(@NotNull Long assigneePersonId, @NotNull Long version) {
}
