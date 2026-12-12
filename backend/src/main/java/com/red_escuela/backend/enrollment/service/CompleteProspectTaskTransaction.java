package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.ProspectTaskResponse;
import com.red_escuela.backend.enrollment.entity.FollowUpContext;
import com.red_escuela.backend.enrollment.entity.PersonFollowUpTask;
import com.red_escuela.backend.enrollment.exception.ProspectTaskNotFoundException;
import com.red_escuela.backend.enrollment.repository.PersonFollowUpTaskRepository;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.identity.specialist.CurrentPersonService;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class CompleteProspectTaskTransaction {

    private final PersonFollowUpTaskRepository taskRepository;
    private final StudentFinder studentFinder;
    private final CurrentPersonService currentPersonService;
    private final ProspectCrmReader crmReader;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public CompleteProspectTaskTransaction(PersonFollowUpTaskRepository taskRepository, StudentFinder studentFinder,
                                           CurrentPersonService currentPersonService, ProspectCrmReader crmReader,
                                           AuditTrail auditTrail, Clock clock) {
        this.taskRepository = taskRepository;
        this.studentFinder = studentFinder;
        this.currentPersonService = currentPersonService;
        this.crmReader = crmReader;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public ProspectTaskResponse complete(Long taskId) {
        PersonFollowUpTask task = taskRepository.findByIdForUpdate(taskId)
                .filter(found -> found.getContext() == FollowUpContext.ADMISSION)
                .orElseThrow(() -> new ProspectTaskNotFoundException(taskId));
        Long studentId = studentFinder.findProspectIdsByPersonIds(List.of(task.getPersonId())).get(task.getPersonId());
        if (studentId == null) {
            throw new ProspectTaskNotFoundException(taskId);
        }
        if (!task.isDone()) {
            String before = task.auditSnapshot();
            task.complete(currentPersonService.resolveCurrentPerson().getId(), LocalDateTime.now(clock));
            taskRepository.saveAndFlush(task);
            auditTrail.record(new AuditRecord(AuditAction.PROSPECT_TASK_COMPLETED, AuditEntityType.PROSPECT_TASK, taskId,
                    before, task.auditSnapshot(), null));
        }
        return crmReader.toTaskResponse(task, studentId);
    }
}
