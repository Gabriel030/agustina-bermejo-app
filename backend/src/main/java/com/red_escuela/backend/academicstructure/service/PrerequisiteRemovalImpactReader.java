package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingRow;
import com.red_escuela.backend.academicstructure.dto.PrerequisiteRemovalPreviewResponse;
import com.red_escuela.backend.academicstructure.dto.PrerequisiteRemovalPreviewResponse.AffectedPlan;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlanMapping;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectPrerequisite;
import com.red_escuela.backend.academicstructure.exception.PrerequisiteNotFoundException;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingStatus;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanMappingRepository;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectPrerequisiteRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PrerequisiteRemovalImpactReader {

    private final ProgramSubjectPrerequisiteRepository prerequisiteRepository;
    private final CurriculumPlanRepository planRepository;
    private final CurriculumPlanMappingRepository mappingRepository;
    private final ProgramSubjectRepository programSubjectRepository;

    public PrerequisiteRemovalImpactReader(ProgramSubjectPrerequisiteRepository prerequisiteRepository,
                                           CurriculumPlanRepository planRepository,
                                           CurriculumPlanMappingRepository mappingRepository,
                                           ProgramSubjectRepository programSubjectRepository) {
        this.prerequisiteRepository = prerequisiteRepository;
        this.planRepository = planRepository;
        this.mappingRepository = mappingRepository;
        this.programSubjectRepository = programSubjectRepository;
    }

    public PrerequisiteRemovalPreviewResponse previewRemoval(Long prerequisiteId) {
        ProgramSubjectPrerequisite prerequisite = prerequisiteRepository.findById(prerequisiteId)
                .orElseThrow(() -> new PrerequisiteNotFoundException(prerequisiteId));
        ProgramSubject target = prerequisite.getProgramSubject();
        ProgramSubject required = prerequisite.getPrerequisiteProgramSubject();
        CurriculumPlan editedPlan = target.getPlan();
        List<AffectedPlan> affectedPlans = planRepository
                .findByProgramIdOrderByVersionNumberAsc(editedPlan.getProgram().getId()).stream()
                .filter(otherPlan -> !otherPlan.getId().equals(editedPlan.getId()))
                .map(otherPlan -> affectedPlanOf(editedPlan, otherPlan, target, required))
                .flatMap(Optional::stream)
                .toList();
        return new PrerequisiteRemovalPreviewResponse(prerequisite.getId(), editedPlan.getId(), target.getId(),
                target.getSubject().getName(), required.getId(), required.getSubject().getName(),
                prerequisite.getRequirementType(), affectedPlans);
    }

    private Optional<AffectedPlan> affectedPlanOf(CurriculumPlan editedPlan, CurriculumPlan otherPlan,
                                                  ProgramSubject target, ProgramSubject required) {
        Optional<AffectedPlan> viaForwardMapping = publishedMapping(editedPlan.getId(), otherPlan.getId())
                .flatMap(mapping -> impactOf(mapping, true, otherPlan, target, required));
        if (viaForwardMapping.isPresent()) {
            return viaForwardMapping;
        }
        return publishedMapping(otherPlan.getId(), editedPlan.getId())
                .flatMap(mapping -> impactOf(mapping, false, otherPlan, target, required));
    }

    private Optional<CurriculumPlanMapping> publishedMapping(Long fromPlanId, Long toPlanId) {
        return mappingRepository.findByFromPlanIdAndToPlanIdAndStatus(fromPlanId, toPlanId, PlanMappingStatus.PUBLISHED);
    }

    private Optional<AffectedPlan> impactOf(CurriculumPlanMapping mapping, boolean editedPlanIsOrigin,
                                            CurriculumPlan otherPlan, ProgramSubject target, ProgramSubject required) {
        Set<Long> otherTargets = counterpartsOf(mapping, editedPlanIsOrigin, target.getSubject().getId());
        Set<Long> otherRequired = counterpartsOf(mapping, editedPlanIsOrigin, required.getSubject().getId());
        if (otherPlanRequires(otherPlan.getId(), otherTargets, otherRequired)) {
            return Optional.of(new AffectedPlan(otherPlan.getId(), otherPlan.getName(), otherPlan.getVersionNumber(),
                    mapping.getId()));
        }
        return Optional.empty();
    }

    private Set<Long> counterpartsOf(CurriculumPlanMapping mapping, boolean editedPlanIsOrigin, Long subjectId) {
        Function<PlanMappingRow, Long> editedSide = editedPlanIsOrigin ? PlanMappingRow::fromSubjectId : PlanMappingRow::toSubjectId;
        Function<PlanMappingRow, Long> otherSide = editedPlanIsOrigin ? PlanMappingRow::toSubjectId : PlanMappingRow::fromSubjectId;
        return mapping.rows().stream()
                .filter(row -> row.kind().hasOriginAndDestination())
                .filter(row -> subjectId.equals(editedSide.apply(row)))
                .map(otherSide)
                .collect(Collectors.toSet());
    }

    private boolean otherPlanRequires(Long otherPlanId, Set<Long> targetSubjectIds, Set<Long> requiredSubjectIds) {
        return targetSubjectIds.stream()
                .flatMap(subjectId -> programSubjectRepository.findByPlanIdAndSubjectId(otherPlanId, subjectId).stream())
                .anyMatch(otherTarget -> requiresAnyOf(otherTarget, requiredSubjectIds));
    }

    private boolean requiresAnyOf(ProgramSubject otherTarget, Set<Long> requiredSubjectIds) {
        return prerequisiteRepository.findByProgramSubjectId(otherTarget.getId()).stream()
                .map(existing -> existing.getPrerequisiteProgramSubject().getSubject().getId())
                .anyMatch(requiredSubjectIds::contains);
    }
}
