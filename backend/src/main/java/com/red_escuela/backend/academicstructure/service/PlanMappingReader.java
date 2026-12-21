package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingFacts;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingValidation;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingValidator;
import com.red_escuela.backend.academicstructure.dto.CurriculumPlanMappingResponse;
import com.red_escuela.backend.academicstructure.dto.CurriculumPlanMappingSummaryResponse;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlanMapping;
import com.red_escuela.backend.academicstructure.exception.CurriculumPlanMappingNotFoundException;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanMappingRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PlanMappingReader {

    private final CurriculumPlanMappingRepository mappingRepository;
    private final PlanMappingFactsReader factsReader;

    public PlanMappingReader(CurriculumPlanMappingRepository mappingRepository, PlanMappingFactsReader factsReader) {
        this.mappingRepository = mappingRepository;
        this.factsReader = factsReader;
    }

    public List<CurriculumPlanMappingSummaryResponse> listTowards(Long toPlanId) {
        factsReader.planOf(toPlanId);
        return mappingRepository.findByToPlanIdOrderByFromPlanIdAscVersionDesc(toPlanId).stream()
                .map(CurriculumPlanMappingSummaryResponse::from)
                .toList();
    }

    public CurriculumPlanMappingResponse get(Long mappingId) {
        CurriculumPlanMapping mapping = mappingRepository.findById(mappingId)
                .orElseThrow(() -> new CurriculumPlanMappingNotFoundException(mappingId));
        PlanMappingFacts facts = factsReader.factsOf(mapping.getFromPlanId(), mapping.getToPlanId(), mapping.rows());
        PlanMappingValidation validation = PlanMappingValidator.validate(facts);
        CurriculumPlan fromPlan = factsReader.planOf(mapping.getFromPlanId());
        CurriculumPlan toPlan = factsReader.planOf(mapping.getToPlanId());
        return CurriculumPlanMappingResponse.from(mapping, fromPlan, toPlan, facts, validation);
    }
}
