package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.PrerequisiteRequirements;
import com.red_escuela.backend.academicstructure.dto.PrerequisiteResponse;
import com.red_escuela.backend.academicstructure.dto.UpdatePrerequisiteRequirementsRequest;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectPrerequisite;
import com.red_escuela.backend.academicstructure.exception.PrerequisiteNotFoundException;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectPrerequisiteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PrerequisiteRequirementsUpdater {

    private final ProgramSubjectPrerequisiteRepository prerequisiteRepository;
    private final CurriculumPlanEditPolicy editPolicy;
    private final PrerequisiteHistoryRecorder historyRecorder;

    public PrerequisiteRequirementsUpdater(ProgramSubjectPrerequisiteRepository prerequisiteRepository,
                                           CurriculumPlanEditPolicy editPolicy,
                                           PrerequisiteHistoryRecorder historyRecorder) {
        this.prerequisiteRepository = prerequisiteRepository;
        this.editPolicy = editPolicy;
        this.historyRecorder = historyRecorder;
    }

    @Transactional
    public PrerequisiteResponse update(Long prerequisiteId, UpdatePrerequisiteRequirementsRequest request) {
        ProgramSubjectPrerequisite prerequisite = prerequisiteRepository.findById(prerequisiteId)
                .orElseThrow(() -> new PrerequisiteNotFoundException(prerequisiteId));
        editPolicy.lockEditableStructureOf(prerequisite.getProgramSubject().getPlan().getId());
        PrerequisiteRequirements requested = PrerequisiteRequirementsResolver.resolve(
                request.requirementType(), request.examRequirementType(), request.promotionRequirementType());
        if (requested.equals(prerequisite.requirements())) {
            return PrerequisiteResponse.from(prerequisite);
        }
        prerequisite.applyRequirements(requested);
        ProgramSubjectPrerequisite saved = prerequisiteRepository.saveAndFlush(prerequisite);
        historyRecorder.recordPrerequisiteUpdated(saved);
        return PrerequisiteResponse.from(saved);
    }
}
