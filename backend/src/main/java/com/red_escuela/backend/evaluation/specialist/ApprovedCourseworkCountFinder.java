package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.api.SectionFinder;
import com.red_escuela.backend.academicstructure.exception.SectionNotFoundException;
import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.evaluation.entity.SectionEvaluationConfig;
import com.red_escuela.backend.evaluation.entity.SectionEvaluationConfigStatus;
import com.red_escuela.backend.evaluation.repository.SectionEvaluationConfigRepository;
import org.springframework.stereotype.Component;

@Component
public class ApprovedCourseworkCountFinder {

    private final SectionEvaluationConfigRepository configRepository;
    private final SectionFinder sectionFinder;
    private final SectionEvaluationSchemeLoader schemeLoader;

    public ApprovedCourseworkCountFinder(SectionEvaluationConfigRepository configRepository,
                                         SectionFinder sectionFinder,
                                         SectionEvaluationSchemeLoader schemeLoader) {
        this.configRepository = configRepository;
        this.sectionFinder = sectionFinder;
        this.schemeLoader = schemeLoader;
    }

    public int findExpectedCount(SectionKind kind, Long sectionId) {
        if (kind != SectionKind.PROGRAM) {
            return 0;
        }
        return expectedCountOf(configRepository.findBySubjectSectionId(sectionId).orElse(null), schemeOf(sectionId));
    }

    private EvaluationScheme schemeOf(Long sectionId) {
        try {
            return schemeLoader.ofProgramSection(sectionFinder.findProgramSectionEntity(sectionId));
        } catch (SectionNotFoundException e) {
            return null;
        }
    }

    public int expectedCountOf(SectionEvaluationConfig config, EvaluationScheme scheme) {
        if (config != null && config.getStatus() == SectionEvaluationConfigStatus.APPROVED && config.getTpCount() != null) {
            return config.getTpCount();
        }
        return scheme == null || scheme.getTpCountExpected() == null ? 0 : scheme.getTpCountExpected();
    }
}
