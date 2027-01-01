package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.CreateProspectTaskRequest;
import com.red_escuela.backend.enrollment.dto.ProspectTaskResponse;
import com.red_escuela.backend.enrollment.entity.FollowUpContext;
import com.red_escuela.backend.enrollment.entity.PersonFollowUpTask;
import com.red_escuela.backend.enrollment.exception.ProspectAssigneeNotEligibleException;
import com.red_escuela.backend.enrollment.repository.PersonFollowUpTaskRepository;
import com.red_escuela.backend.identity.api.AssignableOwnerRoleFinder;
import com.red_escuela.backend.identity.api.PersonRoleNamesFinder;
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
import java.util.Objects;

@Service
public class CreateProspectTaskTransaction {

    private final ProspectAccess prospectAccess;
    private final PersonFollowUpTaskRepository taskRepository;
    private final CurrentPersonService currentPersonService;
    private final PersonRoleNamesFinder personRoleNamesFinder;
    private final AssignableOwnerRoleFinder assignableOwnerRoleFinder;
    private final ProspectCrmReader crmReader;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public CreateProspectTaskTransaction(ProspectAccess prospectAccess, PersonFollowUpTaskRepository taskRepository,
                                         CurrentPersonService currentPersonService, PersonRoleNamesFinder personRoleNamesFinder, AssignableOwnerRoleFinder assignableOwnerRoleFinder,
                                         ProspectCrmReader crmReader, AuditTrail auditTrail, Clock clock) {
        this.prospectAccess = prospectAccess;
        this.taskRepository = taskRepository;
        this.currentPersonService = currentPersonService;
        this.personRoleNamesFinder = personRoleNamesFinder;
        this.assignableOwnerRoleFinder = assignableOwnerRoleFinder;
        this.crmReader = crmReader;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public ProspectTaskResponse create(Long studentId, CreateProspectTaskRequest request) {
        Long personId = prospectAccess.requirePersonId(studentId);
        Long creatorId = currentPersonService.resolveCurrentPerson().getId();
        Long assigneeId = Objects.requireNonNullElse(request.assignedPersonId(), creatorId);
        requireEligibleAssignee(assigneeId);
        PersonFollowUpTask task = taskRepository.saveAndFlush(PersonFollowUpTask.create(personId, FollowUpContext.ADMISSION,
                request.description().strip(), request.dueDate(), assigneeId, creatorId, LocalDateTime.now(clock)));
        auditTrail.record(new AuditRecord(AuditAction.PROSPECT_TASK_CREATED, AuditEntityType.PROSPECT_TASK, task.getId(),
                null, task.auditSnapshot(), null));
        return crmReader.toTaskResponse(task, studentId);
    }

    private void requireEligibleAssignee(Long assigneeId) {
        List<String> roleNames = personRoleNamesFinder.findRoleNamesByPersonId(List.of(assigneeId))
                .getOrDefault(assigneeId, List.of());
        if (!assignableOwnerRoleFinder.canOwnWithAnyRole(roleNames)) {
            throw new ProspectAssigneeNotEligibleException(assigneeId);
        }
    }
}
