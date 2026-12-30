package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.prerequisite.PrerequisiteHistoryAction;
import com.red_escuela.backend.academicstructure.domain.prerequisite.PrerequisiteRelationKind;
import com.red_escuela.backend.academicstructure.entity.PrerequisiteHistoryEntry;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectCorequisite;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectPrerequisite;
import com.red_escuela.backend.academicstructure.repository.PrerequisiteHistoryRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(propagation = Propagation.MANDATORY)
public class PrerequisiteHistoryRecorder {

    private final PrerequisiteHistoryRepository historyRepository;
    private final CurrentActorFinder currentActorFinder;
    private final Clock clock;

    public PrerequisiteHistoryRecorder(PrerequisiteHistoryRepository historyRepository,
                                       CurrentActorFinder currentActorFinder, Clock clock) {
        this.historyRepository = historyRepository;
        this.currentActorFinder = currentActorFinder;
        this.clock = clock;
    }

    public void recordPrerequisiteCreated(ProgramSubjectPrerequisite prerequisite) {
        recordPrerequisite(prerequisite, PrerequisiteHistoryAction.CREATED);
    }

    public void recordPrerequisiteRemoved(ProgramSubjectPrerequisite prerequisite) {
        recordPrerequisite(prerequisite, PrerequisiteHistoryAction.REMOVED);
    }

    public void recordPrerequisiteUpdated(ProgramSubjectPrerequisite prerequisite) {
        recordPrerequisite(prerequisite, PrerequisiteHistoryAction.UPDATED);
    }

    public void recordCorequisiteCreated(ProgramSubjectCorequisite corequisite) {
        recordCorequisite(corequisite, PrerequisiteHistoryAction.CREATED);
    }

    public void recordCorequisiteRemoved(ProgramSubjectCorequisite corequisite) {
        recordCorequisite(corequisite, PrerequisiteHistoryAction.REMOVED);
    }

    private void recordPrerequisite(ProgramSubjectPrerequisite prerequisite, PrerequisiteHistoryAction action) {
        ProgramSubject target = prerequisite.getProgramSubject();
        ProgramSubject required = prerequisite.getPrerequisiteProgramSubject();
        historyRepository.save(entryBuilder(target, required, action)
                .relationKind(PrerequisiteRelationKind.PREREQUISITE)
                .requirementType(prerequisite.getRequirementType())
                .examRequirementType(prerequisite.getExamRequirementType())
                .promotionRequirementType(prerequisite.getPromotionRequirementType())
                .build());
    }

    private void recordCorequisite(ProgramSubjectCorequisite corequisite, PrerequisiteHistoryAction action) {
        ProgramSubject target = corequisite.getProgramSubject();
        ProgramSubject required = corequisite.getCorequisiteProgramSubject();
        historyRepository.save(entryBuilder(target, required, action)
                .relationKind(PrerequisiteRelationKind.COREQUISITE)
                .build());
    }

    private PrerequisiteHistoryEntry.PrerequisiteHistoryEntryBuilder entryBuilder(
            ProgramSubject target, ProgramSubject required, PrerequisiteHistoryAction action) {
        return PrerequisiteHistoryEntry.builder()
                .planId(target.getPlan().getId())
                .programSubjectId(target.getId())
                .prerequisiteProgramSubjectId(required.getId())
                .action(action)
                .targetSubjectName(target.getSubject().getName())
                .prerequisiteSubjectName(required.getSubject().getName())
                .actorPersonId(currentActorFinder.findCurrentPersonId().orElse(null))
                .occurredAt(LocalDateTime.now(clock));
    }
}
