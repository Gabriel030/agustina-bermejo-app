package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.planmapping.CurriculumPlanPrecheck;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanSubjectEntry;
import com.red_escuela.backend.academicstructure.dto.CurriculumPlanPrecheckResponse;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CurriculumPlanPrecheckReader {

    private final CurriculumPlanRepository curriculumPlanRepository;
    private final PlanMappingFactsReader factsReader;

    public CurriculumPlanPrecheckReader(CurriculumPlanRepository curriculumPlanRepository,
                                        PlanMappingFactsReader factsReader) {
        this.curriculumPlanRepository = curriculumPlanRepository;
        this.factsReader = factsReader;
    }

    public CurriculumPlanPrecheckResponse precheck(Long planId) {
        CurriculumPlan plan = factsReader.planOf(planId);
        Optional<CurriculumPlan> previousPlan = previousVersionOf(plan);
        List<PlanSubjectEntry> entries = factsReader.entriesOf(planId);
        List<PlanSubjectEntry> previousEntries = previousPlan.map(CurriculumPlan::getId).map(factsReader::entriesOf)
                .orElse(List.of());
        CurriculumPlanPrecheck precheck = CurriculumPlanPrecheck.of(entries, previousEntries,
                factsReader.creditsOf(plan, entries));
        Long previousPlanId = previousPlan.map(CurriculumPlan::getId).orElse(null);
        return CurriculumPlanPrecheckResponse.from(planId, previousPlanId, precheck);
    }

    private Optional<CurriculumPlan> previousVersionOf(CurriculumPlan plan) {
        return curriculumPlanRepository.findByProgramIdOrderByVersionNumberAsc(plan.getProgram().getId()).stream()
                .filter(candidate -> candidate.getVersionNumber() < plan.getVersionNumber())
                .reduce((earlier, later) -> later);
    }
}
