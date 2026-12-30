package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.CurriculumPlanNotFoundException;
import com.red_escuela.backend.academicstructure.dto.PlanCorrectionHistoryEntryResponse;
import com.red_escuela.backend.academicstructure.entity.PlanStructureCorrection;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import com.red_escuela.backend.academicstructure.repository.PlanStructureCorrectionRepository;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class PlanCorrectionHistoryReader {

    private final PlanStructureCorrectionRepository correctionRepository;
    private final CurriculumPlanRepository planRepository;
    private final PersonNameFinder personNameFinder;

    public PlanCorrectionHistoryReader(PlanStructureCorrectionRepository correctionRepository,
                                       CurriculumPlanRepository planRepository, PersonNameFinder personNameFinder) {
        this.correctionRepository = correctionRepository;
        this.planRepository = planRepository;
        this.personNameFinder = personNameFinder;
    }

    public List<PlanCorrectionHistoryEntryResponse> listByPlan(Long planId) {
        if (!planRepository.existsById(planId)) {
            throw new CurriculumPlanNotFoundException(planId);
        }
        List<PlanStructureCorrection> corrections = correctionRepository.findByPlanIdOrderByCreatedAtDesc(planId);
        Set<Long> actorIds = corrections.stream().map(PlanStructureCorrection::getActorPersonId)
                .collect(Collectors.toSet());
        Map<Long, String> actorNames = personNameFinder.findFullNamesByPersonId(actorIds);
        return corrections.stream()
                .map(correction -> PlanCorrectionHistoryEntryResponse.from(correction,
                        actorNames.get(correction.getActorPersonId())))
                .toList();
    }
}
