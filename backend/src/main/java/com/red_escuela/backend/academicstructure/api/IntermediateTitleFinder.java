package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.entity.CurriculumPlanIntermediateTitle;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanIntermediateTitleRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;

@Component
@Transactional(readOnly = true)
public class IntermediateTitleFinder {

    private final CurriculumPlanIntermediateTitleRepository titleRepository;

    public IntermediateTitleFinder(CurriculumPlanIntermediateTitleRepository titleRepository) {
        this.titleRepository = titleRepository;
    }

    public List<IntermediateTitleView> findActiveOfPlan(Long planId) {
        return titleRepository.findByPlanIdAndActiveTrueOrderById(planId).stream()
                .map(this::viewOf)
                .toList();
    }

    public Optional<IntermediateTitleView> findActiveById(Long titleId) {
        return titleRepository.findById(titleId).filter(CurriculumPlanIntermediateTitle::isActive).map(this::viewOf);
    }

    private IntermediateTitleView viewOf(CurriculumPlanIntermediateTitle title) {
        return new IntermediateTitleView(title.getId(), title.getPlan().getId(), title.getName(), title.getValidFrom(),
                title.getValidTo(), title.getMinCredits(), title.getResolution(), new LinkedHashSet<>(title.getProgramSubjectIds()));
    }
}
