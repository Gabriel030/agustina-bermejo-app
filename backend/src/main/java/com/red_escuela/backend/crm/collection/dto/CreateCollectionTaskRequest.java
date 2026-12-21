package com.red_escuela.backend.crm.collection.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.lang.Nullable;

import java.time.LocalDate;

public record CreateCollectionTaskRequest(@NotBlank @Size(max = 300) String description, @NotNull LocalDate dueDate,
                                          @Nullable Long assignedPersonId) {
}
