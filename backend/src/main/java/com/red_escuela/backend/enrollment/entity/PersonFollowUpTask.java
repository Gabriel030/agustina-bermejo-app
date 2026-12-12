package com.red_escuela.backend.enrollment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "person_follow_up_task")
@NoArgsConstructor
@Getter
public class PersonFollowUpTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "person_id", nullable = false)
    private Long personId;

    @Enumerated(EnumType.STRING)
    @Column(name = "context", nullable = false, length = 20)
    private FollowUpContext context;

    @Column(name = "description", nullable = false, length = 300)
    private String description;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "assignee_person_id", nullable = false)
    private Long assigneePersonId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private FollowUpTaskStatus status;

    @Column(name = "created_by_person_id", nullable = false)
    private Long createdByPersonId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "completed_by_person_id")
    private Long completedByPersonId;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    public static PersonFollowUpTask create(Long personId, FollowUpContext context, String description, LocalDate dueDate,
                                            Long assigneePersonId, Long createdByPersonId, LocalDateTime now) {
        PersonFollowUpTask task = new PersonFollowUpTask();
        task.personId = personId;
        task.context = context;
        task.description = description;
        task.dueDate = dueDate;
        task.assigneePersonId = assigneePersonId;
        task.status = FollowUpTaskStatus.OPEN;
        task.createdByPersonId = createdByPersonId;
        task.createdAt = now;
        return task;
    }

    public boolean isDone() {
        return status == FollowUpTaskStatus.DONE;
    }

    public boolean isOverdue(LocalDate today) {
        return status == FollowUpTaskStatus.OPEN && dueDate.isBefore(today);
    }

    public void complete(Long completedByPersonId, LocalDateTime now) {
        this.status = FollowUpTaskStatus.DONE;
        this.completedByPersonId = completedByPersonId;
        this.completedAt = now;
    }

    public String auditSnapshot() {
        return "status=" + status + ",dueDate=" + dueDate + ",assigneePersonId=" + assigneePersonId;
    }
}
