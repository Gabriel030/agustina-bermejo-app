package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.enrollment.entity.FollowUpContext;
import com.red_escuela.backend.enrollment.entity.PersonFollowUpTask;
import com.red_escuela.backend.enrollment.repository.PersonFollowUpTaskRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
public class AdmissionFollowUpTaskWriter {

    private final PersonFollowUpTaskRepository taskRepository;

    public AdmissionFollowUpTaskWriter(PersonFollowUpTaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    @Transactional
    public FollowUpTaskView createTask(Long personId, String description, LocalDate dueDate, Long assigneePersonId,
                                       Long createdByPersonId, LocalDateTime now) {
        PersonFollowUpTask saved = taskRepository.saveAndFlush(PersonFollowUpTask.create(personId, FollowUpContext.ADMISSION,
                description, dueDate, assigneePersonId, createdByPersonId, now));
        return CollectionFollowUpReader.toView(saved);
    }
}
