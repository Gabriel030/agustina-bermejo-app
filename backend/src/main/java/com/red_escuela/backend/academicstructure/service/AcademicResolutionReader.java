package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.AcademicResolutionNotFoundException;
import com.red_escuela.backend.academicstructure.dto.AcademicResolutionResponse;
import com.red_escuela.backend.academicstructure.entity.AcademicResolution;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.repository.AcademicResolutionRepository;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AcademicResolutionReader {

    private final AcademicResolutionRepository resolutionRepository;
    private final CurriculumPlanRepository planRepository;

    public AcademicResolutionReader(AcademicResolutionRepository resolutionRepository,
                                    CurriculumPlanRepository planRepository) {
        this.resolutionRepository = resolutionRepository;
        this.planRepository = planRepository;
    }

    @Transactional(readOnly = true)
    public List<AcademicResolutionResponse> list() {
        List<AcademicResolution> resolutions = resolutionRepository.findAllByOrderByEffectiveFromDescIdDesc();
        Map<Long, List<CurriculumPlan>> plansByResolutionId = planRepository
                .findByResolutionIdInOrderByProgramIdAscVersionNumberAsc(resolutions.stream().map(AcademicResolution::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(plan -> plan.getResolution().getId()));
        return resolutions.stream()
                .map(resolution -> AcademicResolutionResponse.from(resolution,
                        plansByResolutionId.getOrDefault(resolution.getId(), List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public AcademicResolutionResponse get(Long id) {
        AcademicResolution resolution = resolutionRepository.findById(id)
                .orElseThrow(() -> new AcademicResolutionNotFoundException(id));
        return AcademicResolutionResponse.from(resolution, planRepository.findByResolutionIdOrderByProgramIdAscVersionNumberAsc(id));
    }
}
