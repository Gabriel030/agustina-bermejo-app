package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.repository.SubjectSectionRepository;
import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.evaluation.entity.SectionEvaluationConfig;
import com.red_escuela.backend.evaluation.entity.SectionEvaluationConfigStatus;
import com.red_escuela.backend.evaluation.repository.SectionEvaluationConfigRepository;
import org.springframework.stereotype.Component;

@Component
public class ApprovedCourseworkCountFinder {

    private final SectionEvaluationConfigRepository configRepository;
    private final SubjectSectionRepository subjectSectionRepository;
    private final SectionEvaluationSchemeLoader schemeLoader;

    public ApprovedCourseworkCountFinder(SectionEvaluationConfigRepository configRepository,
                                         SubjectSectionRepository subjectSectionRepository,
                                         SectionEvaluationSchemeLoader schemeLoader) {
        this.configRepository = configRepository;
        this.subjectSectionRepository = subjectSectionRepository;
        this.schemeLoader = schemeLoader;
    }

    public int findExpectedCount(SectionKind kind, Long sectionId) {
        if (kind != SectionKind.PROGRAM) {
            return 0;
        }
        EvaluationScheme scheme = subjectSectionRepository.findById(sectionId).map(schemeLoader::ofProgramSection).orElse(null);
        return expectedCountOf(configRepository.findBySubjectSectionId(sectionId).orElse(null), scheme);
    }

    public int expectedCountOf(SectionEvaluationConfig config, EvaluationScheme scheme) {
        if (config != null && config.getStatus() == SectionEvaluationConfigStatus.APPROVED && config.getTpCount() != null) {
            return config.getTpCount();
        }
        return scheme == null || scheme.getTpCountExpected() == null ? 0 : scheme.getTpCountExpected();
    }
}
