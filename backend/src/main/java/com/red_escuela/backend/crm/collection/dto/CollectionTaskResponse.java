package com.red_escuela.backend.crm.collection.dto;

import org.springframework.lang.Nullable;

import java.time.LocalDate;

public record CollectionTaskResponse(Long id, String description, LocalDate dueDate, Long assigneePersonId,
                                     @Nullable String assigneeName, TaskStatus status, boolean overdue) {

    public enum TaskStatus {
        OPEN,
        DONE
    }
}
