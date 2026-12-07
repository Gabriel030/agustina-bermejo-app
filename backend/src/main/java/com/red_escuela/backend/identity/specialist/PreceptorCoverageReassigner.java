package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.api.PreceptorCoverageFinder;
import com.red_escuela.backend.identity.domain.PreceptorCoverageOutcome;
import com.red_escuela.backend.identity.dto.PreceptorCoverageTargetRequest;
import com.red_escuela.backend.identity.dto.ReassignPreceptorCoverageCommand;
import com.red_escuela.backend.identity.dto.ReassignPreceptorCoverageResponse;
import com.red_escuela.backend.identity.dto.ReassignedPreceptorTargetResponse;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PreceptorAssignment;
import com.red_escuela.backend.identity.events.PreceptorTargetKind;
import com.red_escuela.backend.identity.exception.PreceptorAssignmentAlreadyExistsException;
import com.red_escuela.backend.identity.exception.PreceptorCoverageBatchTooLargeException;
import com.red_escuela.backend.identity.exception.PreceptorCoverageDestinationInvalidException;
import com.red_escuela.backend.identity.exception.PreceptorCoverageTargetNotUncoveredException;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.PreceptorAssignmentRepository;
import com.red_escuela.backend.shared.domain.StatusType;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class PreceptorCoverageReassigner {

    public static final int MAX_TARGETS_PER_BATCH = 200;

    private static final String PRECEPTOR_ROLE = "PRECEPTOR";

    private final PersonRepository personRepository;
    private final PreceptorAssignmentRepository preceptorAssignmentRepository;
    private final PreceptorCoverageFinder preceptorCoverageFinder;
    private final IdentityAuditRecorder identityAuditRecorder;

    public PreceptorCoverageReassigner(PersonRepository personRepository,
                                       PreceptorAssignmentRepository preceptorAssignmentRepository,
                                       PreceptorCoverageFinder preceptorCoverageFinder,
                                       IdentityAuditRecorder identityAuditRecorder) {
        this.personRepository = personRepository;
        this.preceptorAssignmentRepository = preceptorAssignmentRepository;
        this.preceptorCoverageFinder = preceptorCoverageFinder;
        this.identityAuditRecorder = identityAuditRecorder;
    }

    @Transactional
    public ReassignPreceptorCoverageResponse reassign(ReassignPreceptorCoverageCommand command) {
        Set<PreceptorCoverageTargetRequest> targets = new LinkedHashSet<>(command.targets());
        if (targets.size() > MAX_TARGETS_PER_BATCH) {
            throw new PreceptorCoverageBatchTooLargeException(MAX_TARGETS_PER_BATCH);
        }
        requireActivePreceptor(command.preceptorId());
        List<ReassignedPreceptorTargetResponse> items = new ArrayList<>();
        for (PreceptorTargetKind kind : PreceptorTargetKind.values()) {
            Set<Long> targetIds = targets.stream()
                    .filter(target -> target.kind() == kind)
                    .map(PreceptorCoverageTargetRequest::targetId)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            if (!targetIds.isEmpty()) {
                items.addAll(reassignKind(kind, targetIds, command));
            }
        }
        int alreadyAssigned = (int) items.stream().filter(item -> item.outcome() == PreceptorCoverageOutcome.ALREADY_ASSIGNED).count();
        identityAuditRecorder.recordPreceptorCoverageReassigned(command.preceptorId(), items.size(),
                items.size() - alreadyAssigned, alreadyAssigned);
        return new ReassignPreceptorCoverageResponse(command.preceptorId(), items.size() - alreadyAssigned,
                alreadyAssigned, items);
    }

    private List<ReassignedPreceptorTargetResponse> reassignKind(PreceptorTargetKind kind, Set<Long> targetIds,
                                                                  ReassignPreceptorCoverageCommand command) {
        Map<Long, List<PreceptorAssignment>> currentByTarget = currentAssignments(kind, targetIds).stream()
                .collect(Collectors.groupingBy(assignment -> targetIdOf(kind, assignment)));
        Set<Long> uncovered = preceptorCoverageFinder.targetIdsWithoutActivePreceptor(kind, targetIds);
        List<ReassignedPreceptorTargetResponse> results = new ArrayList<>();
        for (Long targetId : targetIds) {
            List<PreceptorAssignment> current = currentByTarget.getOrDefault(targetId, List.of());
            boolean destinationAlreadyHolds = current.stream()
                    .anyMatch(assignment -> assignment.getPersonId().equals(command.preceptorId()));
            if (destinationAlreadyHolds) {
                results.add(new ReassignedPreceptorTargetResponse(kind, targetId,
                        PreceptorCoverageOutcome.ALREADY_ASSIGNED, List.of()));
                continue;
            }
            if (current.isEmpty() || !uncovered.contains(targetId)) {
                throw new PreceptorCoverageTargetNotUncoveredException(kind, targetId);
            }
            results.add(replaceOrphans(kind, targetId, current, command));
        }
        return results;
    }

    private ReassignedPreceptorTargetResponse replaceOrphans(PreceptorTargetKind kind, Long targetId,
                                                              List<PreceptorAssignment> orphans,
                                                              ReassignPreceptorCoverageCommand command) {
        for (PreceptorAssignment orphan : orphans) {
            preceptorAssignmentRepository.delete(orphan);
            identityAuditRecorder.recordPreceptorUnassigned(orphan);
        }
        preceptorAssignmentRepository.flush();
        PreceptorAssignment saved = saveAssignment(kind, targetId, command);
        identityAuditRecorder.recordPreceptorAssigned(saved);
        return new ReassignedPreceptorTargetResponse(kind, targetId, PreceptorCoverageOutcome.REASSIGNED,
                orphans.stream().map(PreceptorAssignment::getPersonId).toList());
    }

    private PreceptorAssignment saveAssignment(PreceptorTargetKind kind, Long targetId, ReassignPreceptorCoverageCommand command) {
        PreceptorAssignment.PreceptorAssignmentBuilder builder = PreceptorAssignment.builder()
                .personId(command.preceptorId())
                .createdBy(command.actorId());
        switch (kind) {
            case SUBJECT_SECTION -> builder.subjectSectionId(targetId);
            case COURSE_SECTION -> builder.courseSectionId(targetId);
            case PROGRAM_COHORT -> builder.programCohortId(targetId);
            case COURSE -> builder.courseId(targetId);
        }
        try {
            return preceptorAssignmentRepository.saveAndFlush(builder.build());
        } catch (DataIntegrityViolationException e) {
            throw new PreceptorAssignmentAlreadyExistsException(command.preceptorId());
        }
    }

    private List<PreceptorAssignment> currentAssignments(PreceptorTargetKind kind, Collection<Long> targetIds) {
        return switch (kind) {
            case SUBJECT_SECTION -> preceptorAssignmentRepository.findBySubjectSectionIdIn(targetIds);
            case COURSE_SECTION -> preceptorAssignmentRepository.findByCourseSectionIdIn(targetIds);
            case PROGRAM_COHORT -> preceptorAssignmentRepository.findByProgramCohortIdIn(targetIds);
            case COURSE -> preceptorAssignmentRepository.findByCourseIdIn(targetIds);
        };
    }

    private Long targetIdOf(PreceptorTargetKind kind, PreceptorAssignment assignment) {
        return switch (kind) {
            case SUBJECT_SECTION -> assignment.getSubjectSectionId();
            case COURSE_SECTION -> assignment.getCourseSectionId();
            case PROGRAM_COHORT -> assignment.getProgramCohortId();
            case COURSE -> assignment.getCourseId();
        };
    }

    private void requireActivePreceptor(Long personId) {
        Person person = personRepository.findAllWithRolesByIdIn(List.of(personId)).stream()
                .findFirst()
                .orElseThrow(() -> new PreceptorCoverageDestinationInvalidException(personId));
        boolean isPreceptor = person.getRoles().stream().anyMatch(role -> PRECEPTOR_ROLE.equals(role.getName()));
        if (!isPreceptor || person.getStatus() != StatusType.ACTIVE) {
            throw new PreceptorCoverageDestinationInvalidException(personId);
        }
    }
}
