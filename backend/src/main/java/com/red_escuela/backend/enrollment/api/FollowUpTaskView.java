package com.red_escuela.backend.enrollment.api;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record FollowUpTaskView(Long id, Long personId, String description, LocalDate dueDate, Long assigneePersonId,
                               boolean done, LocalDateTime createdAt) {

    public boolean overdueOn(LocalDate today) {
        return !done && dueDate.isBefore(today);
    }
}
