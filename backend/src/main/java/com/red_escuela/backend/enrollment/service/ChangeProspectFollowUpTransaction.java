package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.ChangeProspectFollowUpRequest;
import com.red_escuela.backend.enrollment.dto.ProspectFollowUpResponse;
import com.red_escuela.backend.enrollment.entity.ProspectFollowUp;
import com.red_escuela.backend.enrollment.exception.ProspectAssigneeNotEligibleException;
import com.red_escuela.backend.enrollment.exception.ProspectFollowUpStaleException;
import com.red_escuela.backend.enrollment.exception.ProspectNotFoundException;
import com.red_escuela.backend.enrollment.exception.ProspectStageNotSelectableException;
import com.red_escuela.backend.enrollment.policy.ProspectAssigneePolicy;
import com.red_escuela.backend.enrollment.repository.ProspectFollowUpRepository;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import com.red_escuela.backend.identity.api.PersonRoleNamesFinder;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Service
public class ChangeProspectFollowUpTransaction {

    private final StudentFinder studentFinder;
    private final ProspectFollowUpRepository followUpRepository;
    private final PersonRoleNamesFinder personRoleNamesFinder;
    private final PersonNameFinder personNameFinder;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public ChangeProspectFollowUpTransaction(StudentFinder studentFinder, ProspectFollowUpRepository followUpRepository,
                                             PersonRoleNamesFinder personRoleNamesFinder, PersonNameFinder personNameFinder,
                                             AuditTrail auditTrail, Clock clock) {
        this.studentFinder = studentFinder;
        this.followUpRepository = followUpRepository;
        this.personRoleNamesFinder = personRoleNamesFinder;
        this.personNameFinder = personNameFinder;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public ProspectFollowUpResponse change(Long studentId, ChangeProspectFollowUpRequest request) {
        requireProspect(studentId);
        LocalDateTime now = LocalDateTime.now(clock);
        ProspectFollowUp followUp = followUpRepository.findById(studentId)
                .orElseGet(() -> followUpRepository.saveAndFlush(ProspectFollowUp.open(studentId, null, now)));
        if (!followUp.hasVersion(request.version())) {
            throw new ProspectFollowUpStaleException(studentId);
        }
        if (!followUp.differsFrom(request.stage(), request.source(), request.assignedPersonId())) {
            return ProspectFollowUpResponse.from(followUp, assigneeName(followUp.getAssignedPersonId()));
        }
        requireSelectableStage(followUp, request);
        requireEligibleAssignee(followUp, request);
        String before = followUp.auditSnapshot();
        followUp.update(request.stage(), request.source(), request.assignedPersonId(), now);
        followUpRepository.saveAndFlush(followUp);
        auditTrail.record(new AuditRecord(AuditAction.PROSPECT_FOLLOW_UP_CHANGED, AuditEntityType.PROSPECT_FOLLOW_UP,
                studentId, before, followUp.auditSnapshot(), null));
        return ProspectFollowUpResponse.from(followUp, assigneeName(followUp.getAssignedPersonId()));
    }

    private void requireProspect(Long studentId) {
        if (studentFinder.requireById(studentId).getOnboardingStatus() != StudentOnboardingStatus.PROSPECTO) {
            throw new ProspectNotFoundException(studentId);
        }
    }

    private static void requireSelectableStage(ProspectFollowUp followUp, ChangeProspectFollowUpRequest request) {
        if (request.stage() != followUp.getStage() && !request.stage().isSelectableByStaff()) {
            throw new ProspectStageNotSelectableException(request.stage().name());
        }
    }

    private void requireEligibleAssignee(ProspectFollowUp followUp, ChangeProspectFollowUpRequest request) {
        Long assigneeId = request.assignedPersonId();
        if (assigneeId == null || Objects.equals(assigneeId, followUp.getAssignedPersonId())) {
            return;
        }
        List<String> roleNames = personRoleNamesFinder.findRoleNamesByPersonId(List.of(assigneeId))
                .getOrDefault(assigneeId, List.of());
        if (!ProspectAssigneePolicy.canBeAssigned(roleNames)) {
            throw new ProspectAssigneeNotEligibleException(assigneeId);
        }
    }

    private String assigneeName(Long personId) {
        return Optional.ofNullable(personId)
                .map(id -> personNameFinder.findFullNamesByPersonId(List.of(id)))
                .map((Map<Long, String> names) -> names.get(personId))
                .orElse(null);
    }
}
