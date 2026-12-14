package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.repository.CurriculumPlanIntermediateTitleRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;

@Component
@Transactional(readOnly = true)
public class IntermediateTitleFinder {

    private final CurriculumPlanIntermediateTitleRepository titleRepository;

    public IntermediateTitleFinder(CurriculumPlanIntermediateTitleRepository titleRepository) {
        this.titleRepository = titleRepository;
    }

    public List<IntermediateTitleView> findActiveOfPlan(Long planId) {
        return titleRepository.findByPlanIdAndActiveTrueOrderById(planId).stream()
                .map(title -> new IntermediateTitleView(title.getId(), planId, title.getName(), title.getValidFrom(),
                        title.getValidTo(), title.getMinCredits(), new LinkedHashSet<>(title.getProgramSubjectIds())))
                .toList();
    }
}
