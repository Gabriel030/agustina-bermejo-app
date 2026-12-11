package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.domain.SectionRef;
import com.red_escuela.backend.evaluation.dto.SectionEvaluationConfigResponse;
import com.red_escuela.backend.evaluation.entity.SectionEvaluationConfig;
import com.red_escuela.backend.evaluation.repository.SectionEvaluationConfigRepository;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SectionEvaluationConfigResponseAssembler {

    private final SectionEvaluationConfigInstructorAccessChecker instructorAccess;
    private final SectionEvaluationConfigRepository configRepository;
    private final SectionEvaluationConfigDueDaysReader dueDaysReader;
    private final SectionEvaluationSchemeLoader schemeLoader;

    public SectionEvaluationConfigResponseAssembler(SectionEvaluationConfigInstructorAccessChecker instructorAccess,
                                                    SectionEvaluationConfigRepository configRepository,
                                                    SectionEvaluationConfigDueDaysReader dueDaysReader,
                                                    SectionEvaluationSchemeLoader schemeLoader) {
        this.schemeLoader = schemeLoader;
        this.instructorAccess = instructorAccess;
        this.configRepository = configRepository;
        this.dueDaysReader = dueDaysReader;
    }

    public SectionEvaluationConfigResponse assembleForStaff(SectionEvaluationConfig detachedConfig) {
        SectionEvaluationConfig config = reload(detachedConfig);
        return SectionEvaluationConfigResponse.from(config, schemeLoader.ofConfig(config),
                instructorAccess.listInstructors(SectionEvaluationConfigOwner.sectionRefOf(config)));
    }

    public SectionEvaluationConfigResponse assembleForInstructor(SectionEvaluationConfig detachedConfig, Long instructorId) {
        SectionEvaluationConfig config = reload(detachedConfig);
        SectionRef section = SectionEvaluationConfigOwner.sectionRefOf(config);
        boolean isLead = instructorAccess.isLeadInstructor(section, instructorId);
        boolean editableByLead = isLead && config.isEditable();
        boolean submissionWouldBeLate = editableByLead
                && config.withEvaluationConfigDueDays(dueDaysReader.read()).wouldBeMarkedLate(ApplicationTime.now());
        return SectionEvaluationConfigResponse.from(
                config, schemeLoader.ofConfig(config), instructorAccess.listInstructors(section),
                editableByLead, editableByLead, submissionWouldBeLate);
    }

    private SectionEvaluationConfig reload(SectionEvaluationConfig config) {
        return configRepository.findById(config.getId()).orElse(config);
    }
}
