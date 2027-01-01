package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.ProspectFollowUpResponse;
import com.red_escuela.backend.enrollment.entity.ProspectFollowUp;
import com.red_escuela.backend.enrollment.exception.ProspectAlreadyAssignedException;
import com.red_escuela.backend.enrollment.exception.ProspectAssigneeNotEligibleException;
import com.red_escuela.backend.enrollment.exception.ProspectFollowUpStaleException;
import com.red_escuela.backend.enrollment.repository.ProspectFollowUpRepository;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import com.red_escuela.backend.identity.api.AssignableOwnerRoleFinder;
import com.red_escuela.backend.identity.api.PersonRoleNamesFinder;
import com.red_escuela.backend.identity.entity.Person;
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
public class ClaimProspectTransaction {

    private final ProspectAccess prospectAccess;
    private final ProspectFollowUpRepository followUpRepository;
    private final CurrentPersonService currentPersonService;
    private final PersonRoleNamesFinder personRoleNamesFinder;
    private final AssignableOwnerRoleFinder assignableOwnerRoleFinder;
    private final PersonNameFinder personNameFinder;
    private final AuditTrail auditTrail;
    private final Clock clock;
    private final ProspectInterestFinder interestFinder;

    public ClaimProspectTransaction(ProspectAccess prospectAccess, ProspectFollowUpRepository followUpRepository,
                                    CurrentPersonService currentPersonService, PersonRoleNamesFinder personRoleNamesFinder, AssignableOwnerRoleFinder assignableOwnerRoleFinder,
                                    PersonNameFinder personNameFinder, AuditTrail auditTrail, Clock clock, ProspectInterestFinder interestFinder) {
        this.interestFinder = interestFinder;
        this.prospectAccess = prospectAccess;
        this.followUpRepository = followUpRepository;
        this.currentPersonService = currentPersonService;
        this.personRoleNamesFinder = personRoleNamesFinder;
        this.assignableOwnerRoleFinder = assignableOwnerRoleFinder;
        this.personNameFinder = personNameFinder;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public ProspectFollowUpResponse claim(Long studentId, Long expectedVersion) {
        prospectAccess.requirePersonId(studentId);
        LocalDateTime now = LocalDateTime.now(clock);
        ProspectFollowUp followUp = followUpRepository.findById(studentId)
                .orElseGet(() -> followUpRepository.saveAndFlush(ProspectFollowUp.open(studentId, null, now)));
        if (!followUp.hasVersion(expectedVersion)) {
            throw new ProspectFollowUpStaleException(studentId);
        }
        if (followUp.getAssignedPersonId() != null) {
            throw new ProspectAlreadyAssignedException(studentId);
        }
        Person me = currentPersonService.resolveCurrentPerson();
        requireEligible(me.getId());
        String before = followUp.auditSnapshot();
        followUp.update(followUp.getStage(), followUp.getSource(), me.getId(), followUp.getLossReason(), now);
        followUpRepository.saveAndFlush(followUp);
        auditTrail.record(new AuditRecord(AuditAction.PROSPECT_CLAIMED, AuditEntityType.PROSPECT_FOLLOW_UP, studentId,
                before, followUp.auditSnapshot(), null));
        ProspectFollowUpResponse response = ProspectFollowUpResponse.from(followUp,
                personNameFinder.findFullNamesByPersonId(List.of(me.getId())).get(me.getId()));
        return interestFinder.find(studentId)
                .map(interest -> response.withInterest(interest.programId(), interest.programCohortId()))
                .orElse(response);
    }

    private void requireEligible(Long personId) {
        List<String> roleNames = personRoleNamesFinder.findRoleNamesByPersonId(List.of(personId))
                .getOrDefault(personId, List.of());
        if (!assignableOwnerRoleFinder.canOwnWithAnyRole(roleNames)) {
            throw new ProspectAssigneeNotEligibleException(personId);
        }
    }
}
