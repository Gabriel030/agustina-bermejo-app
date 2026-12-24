package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.AcademicReferenceFinder;
import com.red_escuela.backend.evaluation.domain.ExamBoardTribunalComposition;
import com.red_escuela.backend.evaluation.domain.ExamBoardTribunalPlannedChange;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardInstructor;
import com.red_escuela.backend.evaluation.entity.ExamBoardTribunalChange;
import com.red_escuela.backend.evaluation.entity.ExamBoardTribunalRole;
import com.red_escuela.backend.evaluation.exception.ExamBoardNotFoundException;
import com.red_escuela.backend.evaluation.repository.ExamBoardInstructorRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardTribunalChangeRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ExamBoardTribunalAssigner {

    private final ExamBoardRepository examBoardRepository;
    private final ExamBoardInstructorRepository examBoardInstructorRepository;
    private final ExamBoardTribunalChangeRepository tribunalChangeRepository;
    private final AcademicReferenceFinder academicReferenceFinder;
    private final ExamBoardTribunalMemberValidator tribunalMemberValidator;
    private final CurrentActorFinder currentActorFinder;
    private final EntityManager entityManager;
    private final Clock clock;

    public ExamBoardTribunalAssigner(ExamBoardRepository examBoardRepository,
            ExamBoardInstructorRepository examBoardInstructorRepository,
            ExamBoardTribunalChangeRepository tribunalChangeRepository,
            AcademicReferenceFinder academicReferenceFinder,
            ExamBoardTribunalMemberValidator tribunalMemberValidator,
            CurrentActorFinder currentActorFinder,
            EntityManager entityManager,
            Clock clock) {
        this.examBoardRepository = examBoardRepository;
        this.examBoardInstructorRepository = examBoardInstructorRepository;
        this.tribunalChangeRepository = tribunalChangeRepository;
        this.academicReferenceFinder = academicReferenceFinder;
        this.tribunalMemberValidator = tribunalMemberValidator;
        this.currentActorFinder = currentActorFinder;
        this.entityManager = entityManager;
        this.clock = clock;
    }

    @Transactional
    public ExamBoard replaceTribunal(Long examBoardId, ExamBoardTribunalComposition target) {
        ExamBoard examBoard = examBoardRepository.findById(examBoardId)
                .orElseThrow(() -> new ExamBoardNotFoundException(examBoardId));
        List<ExamBoardInstructor> assignments = new ArrayList<>(examBoardInstructorRepository.findByExamBoardId(examBoardId));
        ExamBoardTribunalComposition current = compositionOf(assignments);
        requireQualifiedNewInstructors(examBoard, current, target);
        List<ExamBoardTribunalPlannedChange> plannedChanges = current.changesTo(target);

        removeInstructorsOutsideOf(examBoard, target, assignments);
        demotePresidentReplacedBy(target, assignments);
        applyTarget(examBoard, target, assignments);
        recordChanges(examBoardId, plannedChanges);
        entityManager.refresh(examBoard);
        return examBoard;
    }

    @Transactional
    public ExamBoard addInstructor(Long examBoardId, Long instructorId) {
        ExamBoard examBoard = examBoardRepository.findById(examBoardId)
                .orElseThrow(() -> new ExamBoardNotFoundException(examBoardId));
        ExamBoardTribunalComposition current = compositionOf(examBoardInstructorRepository.findByExamBoardId(examBoardId));
        if (current.allInstructorIds().contains(instructorId)) {
            return examBoard;
        }
        if (current.presidentInstructorId() == null) {
            return replaceTribunal(examBoardId, ExamBoardTribunalComposition.of(instructorId, current.memberInstructorIds()));
        }
        List<Long> members = new ArrayList<>(current.memberInstructorIds());
        members.add(instructorId);
        return replaceTribunal(examBoardId, ExamBoardTribunalComposition.of(current.presidentInstructorId(), members));
    }

    private ExamBoardTribunalComposition compositionOf(List<ExamBoardInstructor> assignments) {
        Long presidentId = assignments.stream()
                .filter(ExamBoardInstructor::isPresident)
                .map(assignment -> assignment.getInstructor().getId())
                .findFirst()
                .orElse(null);
        List<Long> memberIds = assignments.stream()
                .filter(assignment -> !assignment.isPresident())
                .map(assignment -> assignment.getInstructor().getId())
                .collect(Collectors.toList());
        return ExamBoardTribunalComposition.existing(presidentId, memberIds);
    }

    private void requireQualifiedNewInstructors(ExamBoard examBoard, ExamBoardTribunalComposition current,
                                                ExamBoardTribunalComposition target) {
        List<Long> currentIds = current.allInstructorIds();
        target.allInstructorIds().stream()
                .filter(instructorId -> !currentIds.contains(instructorId))
                .forEach(instructorId -> requireQualified(examBoard, instructorId));
    }

    private void requireQualified(ExamBoard examBoard, Long instructorId) {
        academicReferenceFinder.findInstructor(instructorId);
        tribunalMemberValidator.require(examBoard, instructorId);
    }

    private void removeInstructorsOutsideOf(ExamBoard examBoard, ExamBoardTribunalComposition target,
                                            List<ExamBoardInstructor> assignments) {
        List<Long> keptIds = target.allInstructorIds();
        List<ExamBoardInstructor> removed = assignments.stream()
                .filter(assignment -> !keptIds.contains(assignment.getInstructor().getId()))
                .toList();
        Optional.ofNullable(examBoard.getTribunal()).ifPresent(tribunal -> tribunal.removeAll(removed));
        examBoardInstructorRepository.deleteAll(removed);
        examBoardInstructorRepository.flush();
        assignments.removeAll(removed);
    }

    private void demotePresidentReplacedBy(ExamBoardTribunalComposition target, List<ExamBoardInstructor> assignments) {
        assignments.stream()
                .filter(ExamBoardInstructor::isPresident)
                .filter(assignment -> !assignment.getInstructor().getId().equals(target.presidentInstructorId()))
                .forEach(assignment -> assignment.setRole(ExamBoardTribunalRole.MEMBER));
        examBoardInstructorRepository.flush();
    }

    private void applyTarget(ExamBoard examBoard, ExamBoardTribunalComposition target, List<ExamBoardInstructor> assignments) {
        assign(examBoard, target.presidentInstructorId(), ExamBoardTribunalRole.PRESIDENT, assignments);
        target.memberInstructorIds()
                .forEach(instructorId -> assign(examBoard, instructorId, ExamBoardTribunalRole.MEMBER, assignments));
        examBoardInstructorRepository.flush();
    }

    private void assign(ExamBoard examBoard, Long instructorId, ExamBoardTribunalRole role,
                        List<ExamBoardInstructor> assignments) {
        Optional<ExamBoardInstructor> existing = assignments.stream()
                .filter(assignment -> assignment.getInstructor().getId().equals(instructorId))
                .findFirst();
        if (existing.isPresent()) {
            existing.get().setRole(role);
            return;
        }
        ExamBoardInstructor assignment = new ExamBoardInstructor();
        assignment.setExamBoard(examBoard);
        assignment.setInstructor(academicReferenceFinder.findInstructor(instructorId));
        assignment.setRole(role);
        examBoardInstructorRepository.save(assignment);
    }

    private void recordChanges(Long examBoardId, List<ExamBoardTribunalPlannedChange> plannedChanges) {
        Long actorPersonId = currentActorFinder.findCurrentPersonId().orElse(null);
        LocalDateTime now = LocalDateTime.now(clock);
        List<ExamBoardTribunalChange> changes = plannedChanges.stream()
                .map(planned -> ExamBoardTribunalChange.builder()
                        .examBoardId(examBoardId)
                        .changeType(planned.type())
                        .instructorId(planned.instructorId())
                        .previousInstructorId(planned.previousInstructorId())
                        .actorPersonId(actorPersonId)
                        .occurredAt(now)
                        .build())
                .toList();
        tribunalChangeRepository.saveAll(changes);
    }
}
