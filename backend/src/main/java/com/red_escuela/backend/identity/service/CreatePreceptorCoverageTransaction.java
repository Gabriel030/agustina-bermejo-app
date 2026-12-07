package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.entity.PreceptorCoverageStatus;
import com.red_escuela.backend.identity.dto.CreatePreceptorCoverageCommand;
import com.red_escuela.backend.identity.dto.PreceptorCoverageTargetIds;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PreceptorAssignment;
import com.red_escuela.backend.identity.entity.PreceptorCoverage;
import com.red_escuela.backend.identity.entity.PreceptorCoverageTarget;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.exception.PreceptorCoverageDatesInvalidException;
import com.red_escuela.backend.identity.exception.PreceptorCoverageHolderNotActiveException;
import com.red_escuela.backend.identity.exception.PreceptorCoverageOverlapException;
import com.red_escuela.backend.identity.exception.PreceptorCoverageReplacementAlreadyAssignedException;
import com.red_escuela.backend.identity.exception.PreceptorCoverageReplacementNotActiveException;
import com.red_escuela.backend.identity.exception.PreceptorCoverageSamePersonException;
import com.red_escuela.backend.identity.exception.PreceptorCoverageStartInPastException;
import com.red_escuela.backend.identity.exception.PreceptorCoverageTargetNotAssignedToHolderException;
import com.red_escuela.backend.identity.exception.PreceptorCoverageTargetsRequiredException;
import com.red_escuela.backend.identity.exception.PreceptorRoleRequiredException;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.PreceptorAssignmentRepository;
import com.red_escuela.backend.identity.repository.PreceptorCoverageRepository;
import com.red_escuela.backend.identity.repository.PreceptorCoverageTargetRepository;
import com.red_escuela.backend.identity.specialist.IdentityAuditRecorder;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class CreatePreceptorCoverageTransaction {

    private static final String PRECEPTOR_ROLE = "PRECEPTOR";

    private final PersonRepository personRepository;
    private final PreceptorAssignmentRepository preceptorAssignmentRepository;
    private final PreceptorCoverageRepository preceptorCoverageRepository;
    private final PreceptorCoverageTargetRepository preceptorCoverageTargetRepository;
    private final IdentityAuditRecorder identityAuditRecorder;

    public CreatePreceptorCoverageTransaction(PersonRepository personRepository,
                                              PreceptorAssignmentRepository preceptorAssignmentRepository,
                                              PreceptorCoverageRepository preceptorCoverageRepository,
                                              PreceptorCoverageTargetRepository preceptorCoverageTargetRepository,
                                              IdentityAuditRecorder identityAuditRecorder) {
        this.personRepository = personRepository;
        this.preceptorAssignmentRepository = preceptorAssignmentRepository;
        this.preceptorCoverageRepository = preceptorCoverageRepository;
        this.preceptorCoverageTargetRepository = preceptorCoverageTargetRepository;
        this.identityAuditRecorder = identityAuditRecorder;
    }

    @Transactional
    public Long create(CreatePreceptorCoverageCommand command) {
        PreceptorCoverageTargetIds requested = requestedTargets(command);
        requireValidDates(command);
        requireDifferentPeople(command);
        requireActiveHolder(command.holderPersonId());
        requirePreceptorReplacement(command.replacementPersonId());
        requireHolderOwnsTargets(command, requested);
        requireReplacementDoesNotOwnTargets(command, requested);
        requireNoOverlap(command, requested);
        PreceptorCoverage coverage = preceptorCoverageRepository.saveAndFlush(PreceptorCoverage.builder()
                .holderPersonId(command.holderPersonId())
                .replacementPersonId(command.replacementPersonId())
                .startsOn(command.startsOn())
                .endsOn(command.endsOn())
                .status(PreceptorCoverageStatus.ACTIVE)
                .createdBy(command.actorId())
                .build());
        preceptorCoverageTargetRepository.saveAll(targetsOf(coverage.getId(), requested));
        identityAuditRecorder.recordPreceptorCoverageCreated(coverage, requested.describe());
        return coverage.getId();
    }

    private PreceptorCoverageTargetIds requestedTargets(CreatePreceptorCoverageCommand command) {
        PreceptorCoverageTargetIds requested = new PreceptorCoverageTargetIds(distinct(command.subjectSectionIds()),
                distinct(command.courseSectionIds()), distinct(command.programCohortIds()));
        if (requested.subjectSectionIds().isEmpty() && requested.courseSectionIds().isEmpty()
                && requested.programCohortIds().isEmpty()) {
            throw new PreceptorCoverageTargetsRequiredException();
        }
        return requested;
    }

    private List<Long> distinct(List<Long> ids) {
        return ids == null ? List.of() : ids.stream().distinct().toList();
    }

    private void requireValidDates(CreatePreceptorCoverageCommand command) {
        if (command.endsOn().isBefore(command.startsOn())) {
            throw new PreceptorCoverageDatesInvalidException();
        }
        if (command.startsOn().isBefore(ApplicationTime.today())) {
            throw new PreceptorCoverageStartInPastException();
        }
    }

    private void requireDifferentPeople(CreatePreceptorCoverageCommand command) {
        if (command.holderPersonId().equals(command.replacementPersonId())) {
            throw new PreceptorCoverageSamePersonException();
        }
    }

    private void requireActiveHolder(Long holderPersonId) {
        if (findPerson(holderPersonId).getStatus() != StatusType.ACTIVE) {
            throw new PreceptorCoverageHolderNotActiveException();
        }
    }

    private void requirePreceptorReplacement(Long replacementPersonId) {
        Person replacement = findPerson(replacementPersonId);
        if (replacement.getRoles().stream().noneMatch(role -> PRECEPTOR_ROLE.equals(role.getName()))) {
            throw new PreceptorRoleRequiredException(replacementPersonId);
        }
        if (replacement.getStatus() != StatusType.ACTIVE) {
            throw new PreceptorCoverageReplacementNotActiveException();
        }
    }

    private Person findPerson(Long personId) {
        return personRepository.findAllWithRolesByIdIn(List.of(personId)).stream()
                .findFirst()
                .orElseThrow(() -> new PersonNotFoundException(personId));
    }

    private void requireHolderOwnsTargets(CreatePreceptorCoverageCommand command, PreceptorCoverageTargetIds requested) {
        PreceptorCoverageTargetIds owned = ownedTargets(command.holderPersonId());
        if (!owned.subjectSectionIds().containsAll(requested.subjectSectionIds())
                || !owned.courseSectionIds().containsAll(requested.courseSectionIds())
                || !owned.programCohortIds().containsAll(requested.programCohortIds())) {
            throw new PreceptorCoverageTargetNotAssignedToHolderException();
        }
    }

    private void requireReplacementDoesNotOwnTargets(CreatePreceptorCoverageCommand command, PreceptorCoverageTargetIds requested) {
        PreceptorCoverageTargetIds owned = ownedTargets(command.replacementPersonId());
        if (Stream.of(intersects(owned.subjectSectionIds(), requested.subjectSectionIds()),
                intersects(owned.courseSectionIds(), requested.courseSectionIds()),
                intersects(owned.programCohortIds(), requested.programCohortIds())).anyMatch(Boolean::booleanValue)) {
            throw new PreceptorCoverageReplacementAlreadyAssignedException();
        }
    }

    private PreceptorCoverageTargetIds ownedTargets(Long personId) {
        List<PreceptorAssignment> assignments = preceptorAssignmentRepository.findByPersonId(personId);
        return new PreceptorCoverageTargetIds(idsOf(assignments, PreceptorAssignment::getSubjectSectionId),
                idsOf(assignments, PreceptorAssignment::getCourseSectionId),
                idsOf(assignments, PreceptorAssignment::getProgramCohortId));
    }

    private List<Long> idsOf(List<PreceptorAssignment> assignments, Function<PreceptorAssignment, Long> target) {
        return assignments.stream().map(target).filter(Objects::nonNull).toList();
    }

    private void requireNoOverlap(CreatePreceptorCoverageCommand command, PreceptorCoverageTargetIds requested) {
        List<Long> overlappingIds = preceptorCoverageRepository
                .findByHolderPersonIdAndStatusAndStartsOnLessThanEqualAndEndsOnGreaterThanEqual(command.holderPersonId(),
                        PreceptorCoverageStatus.ACTIVE, command.endsOn(), command.startsOn())
                .stream().map(PreceptorCoverage::getId).toList();
        if (overlappingIds.isEmpty()) {
            return;
        }
        PreceptorCoverageTargetIds existing = PreceptorCoverageTargetIds.of(
                preceptorCoverageTargetRepository.findByCoverageIdInOrderByIdAsc(overlappingIds));
        if (Stream.of(intersects(existing.subjectSectionIds(), requested.subjectSectionIds()),
                intersects(existing.courseSectionIds(), requested.courseSectionIds()),
                intersects(existing.programCohortIds(), requested.programCohortIds())).anyMatch(Boolean::booleanValue)) {
            throw new PreceptorCoverageOverlapException();
        }
    }

    private boolean intersects(List<Long> first, List<Long> second) {
        Set<Long> firstIds = new HashSet<>(first);
        return second.stream().anyMatch(firstIds::contains);
    }

    private List<PreceptorCoverageTarget> targetsOf(Long coverageId, PreceptorCoverageTargetIds requested) {
        return Stream.of(
                        requested.subjectSectionIds().stream().map(id -> PreceptorCoverageTarget.builder().coverageId(coverageId).subjectSectionId(id).build()),
                        requested.courseSectionIds().stream().map(id -> PreceptorCoverageTarget.builder().coverageId(coverageId).courseSectionId(id).build()),
                        requested.programCohortIds().stream().map(id -> PreceptorCoverageTarget.builder().coverageId(coverageId).programCohortId(id).build()))
                .flatMap(Function.identity())
                .collect(Collectors.toList());
    }
}
