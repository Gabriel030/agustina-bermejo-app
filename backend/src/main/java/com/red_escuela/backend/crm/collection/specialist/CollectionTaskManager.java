package com.red_escuela.backend.crm.collection.specialist;

import com.red_escuela.backend.crm.collection.dto.CreateCollectionTaskRequest;
import com.red_escuela.backend.enrollment.api.CollectionFollowUpWriter;
import com.red_escuela.backend.enrollment.api.FollowUpTaskView;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.identity.specialist.CurrentPersonService;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;

@Component
public class CollectionTaskManager {

    private final CollectionCaseKeeper caseKeeper;
    private final CollectionFollowUpWriter followUpWriter;
    private final StudentFinder studentFinder;
    private final CurrentPersonService currentPersonService;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public CollectionTaskManager(CollectionCaseKeeper caseKeeper, CollectionFollowUpWriter followUpWriter,
                                 StudentFinder studentFinder, CurrentPersonService currentPersonService, AuditTrail auditTrail,
                                 Clock clock) {
        this.caseKeeper = caseKeeper;
        this.followUpWriter = followUpWriter;
        this.studentFinder = studentFinder;
        this.currentPersonService = currentPersonService;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public FollowUpTaskView create(Long studentId, CreateCollectionTaskRequest request) {
        caseKeeper.obtain(studentId);
        Long personId = studentFinder.requirePersonIdByStudentId(studentId);
        Long creatorId = currentPersonService.resolveCurrentPerson().getId();
        Long assigneeId = Objects.requireNonNullElse(request.assignedPersonId(), creatorId);
        caseKeeper.requireEligible(assigneeId);
        FollowUpTaskView task = followUpWriter.createTask(personId, request.description().strip(), request.dueDate(), assigneeId,
                creatorId, LocalDateTime.now(clock));
        auditTrail.record(new AuditRecord(AuditAction.COLLECTION_TASK_CREATED, AuditEntityType.COLLECTION_TASK, task.id(), null,
                "dueDate=" + task.dueDate() + ",assigneePersonId=" + task.assigneePersonId(), null));
        return task;
    }

    @Transactional
    public FollowUpTaskView complete(Long studentId, Long taskId) {
        Long personId = studentFinder.requirePersonIdByStudentId(studentId);
        Long actorId = currentPersonService.resolveCurrentPerson().getId();
        FollowUpTaskView task = followUpWriter.completeTask(taskId, personId, actorId, LocalDateTime.now(clock));
        auditTrail.record(new AuditRecord(AuditAction.COLLECTION_TASK_COMPLETED, AuditEntityType.COLLECTION_TASK, task.id(),
                null, "done=" + task.done(), null));
        return task;
    }
}
