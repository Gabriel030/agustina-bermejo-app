package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.ChangeProspectFollowUpRequest;
import com.red_escuela.backend.enrollment.dto.ProspectFollowUpResponse;
import com.red_escuela.backend.enrollment.entity.ProspectFollowUp;
import com.red_escuela.backend.enrollment.events.ProspectLostEvent;
import com.red_escuela.backend.enrollment.entity.ProspectLossReason;
import com.red_escuela.backend.enrollment.entity.ProspectStage;
import com.red_escuela.backend.enrollment.exception.ProspectEnrolledStageLockedException;
import com.red_escuela.backend.enrollment.exception.ProspectLossReasonRequiredException;
import com.red_escuela.backend.enrollment.exception.ProspectAssigneeNotEligibleException;
import com.red_escuela.backend.enrollment.exception.ProspectFollowUpStaleException;
import com.red_escuela.backend.enrollment.exception.ProspectStageNotSelectableException;
import com.red_escuela.backend.enrollment.repository.ProspectFollowUpRepository;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import com.red_escuela.backend.identity.api.AssignableOwnerRoleFinder;
import com.red_escuela.backend.identity.api.PersonRoleNamesFinder;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.context.ApplicationEventPublisher;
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

    private final ProspectAccess prospectAccess;
    private final ProspectFollowUpRepository followUpRepository;
    private final PersonRoleNamesFinder personRoleNamesFinder;
    private final AssignableOwnerRoleFinder assignableOwnerRoleFinder;
    private final PersonNameFinder personNameFinder;
    private final AuditTrail auditTrail;
    private final Clock clock;
    private final ProspectInterestFinder interestFinder;
    private final ApplicationEventPublisher eventPublisher;

    public ChangeProspectFollowUpTransaction(ProspectAccess prospectAccess, ProspectFollowUpRepository followUpRepository,
                                             PersonRoleNamesFinder personRoleNamesFinder, AssignableOwnerRoleFinder assignableOwnerRoleFinder, PersonNameFinder personNameFinder,
                                             AuditTrail auditTrail, Clock clock,
                                             ApplicationEventPublisher eventPublisher, ProspectInterestFinder interestFinder) {
        this.interestFinder = interestFinder;
        this.prospectAccess = prospectAccess;
        this.followUpRepository = followUpRepository;
        this.personRoleNamesFinder = personRoleNamesFinder;
        this.assignableOwnerRoleFinder = assignableOwnerRoleFinder;
        this.personNameFinder = personNameFinder;
        this.auditTrail = auditTrail;
        this.clock = clock;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public ProspectFollowUpResponse change(Long studentId, ChangeProspectFollowUpRequest request) {
        prospectAccess.requirePersonId(studentId);
        LocalDateTime now = LocalDateTime.now(clock);
        ProspectFollowUp followUp = followUpRepository.findById(studentId)
                .orElseGet(() -> followUpRepository.saveAndFlush(ProspectFollowUp.open(studentId, null, now)));
        if (!followUp.hasVersion(request.version())) {
            throw new ProspectFollowUpStaleException(studentId);
        }
        ProspectLossReason lossReason = request.stage() == ProspectStage.LOST ? request.lossReason() : null;
        if (!followUp.differsFrom(request.stage(), request.source(), request.assignedPersonId(), lossReason)) {
            return withInterest(ProspectFollowUpResponse.from(followUp, assigneeName(followUp.getAssignedPersonId())), studentId);
        }
        requireSelectableStage(followUp, request);
        requireLossReason(request);
        requireEligibleAssignee(followUp, request);
        String before = followUp.auditSnapshot();
        followUp.update(request.stage(), request.source(), request.assignedPersonId(), lossReason, now);
        followUpRepository.saveAndFlush(followUp);
        auditTrail.record(new AuditRecord(AuditAction.PROSPECT_FOLLOW_UP_CHANGED, AuditEntityType.PROSPECT_FOLLOW_UP,
                studentId, before, followUp.auditSnapshot(), null));
        if (request.stage() == ProspectStage.LOST) {
            eventPublisher.publishEvent(ProspectLostEvent.lost(studentId));
        }
        return withInterest(ProspectFollowUpResponse.from(followUp, assigneeName(followUp.getAssignedPersonId())), studentId);
    }

    private ProspectFollowUpResponse withInterest(ProspectFollowUpResponse response, Long studentId) {
        return interestFinder.find(studentId)
                .map(interest -> response.withInterest(interest.programId(), interest.programCohortId()))
                .orElse(response);
    }

    private static void requireSelectableStage(ProspectFollowUp followUp, ChangeProspectFollowUpRequest request) {
        if (request.stage() == followUp.getStage()) {
            return;
        }
        if (followUp.isIn(ProspectStage.ENROLLED)) {
            throw new ProspectEnrolledStageLockedException(followUp.getStudentId());
        }
        if (!request.stage().isSelectableByStaff()) {
            throw new ProspectStageNotSelectableException(request.stage().name());
        }
    }

    private static void requireLossReason(ChangeProspectFollowUpRequest request) {
        if (request.stage() == ProspectStage.LOST && request.lossReason() == null) {
            throw new ProspectLossReasonRequiredException();
        }
    }

    private void requireEligibleAssignee(ProspectFollowUp followUp, ChangeProspectFollowUpRequest request) {
        Long assigneeId = request.assignedPersonId();
        if (assigneeId == null || Objects.equals(assigneeId, followUp.getAssignedPersonId())) {
            return;
        }
        List<String> roleNames = personRoleNamesFinder.findRoleNamesByPersonId(List.of(assigneeId))
                .getOrDefault(assigneeId, List.of());
        if (!assignableOwnerRoleFinder.canOwnWithAnyRole(roleNames)) {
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
