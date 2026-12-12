package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.entity.FollowUpTaskStatus;
import com.red_escuela.backend.enrollment.entity.PersonFollowUpTask;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ProspectTaskResponse(
        Long id,
        Long studentId,
        @Schema(nullable = true) String prospectName,
        String description,
        LocalDate dueDate,
        Long assignedPersonId,
        @Schema(nullable = true) String assignedPersonName,
        FollowUpTaskStatus status,
        boolean overdue,
        LocalDateTime createdAt,
        @Schema(nullable = true) LocalDateTime completedAt) {

    public static ProspectTaskResponse from(PersonFollowUpTask task, Long studentId, String prospectName,
                                            String assignedPersonName, LocalDate today) {
        return new ProspectTaskResponse(task.getId(), studentId, prospectName, task.getDescription(), task.getDueDate(),
                task.getAssigneePersonId(), assignedPersonName, task.getStatus(), task.isOverdue(today),
                task.getCreatedAt(), task.getCompletedAt());
    }
}
