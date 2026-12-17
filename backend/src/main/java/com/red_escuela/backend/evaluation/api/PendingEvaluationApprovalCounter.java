package com.red_escuela.backend.evaluation.api;

import com.red_escuela.backend.evaluation.dto.GradePublicationInboxSummary;
import com.red_escuela.backend.evaluation.entity.SectionEvaluationConfigStatus;
import com.red_escuela.backend.evaluation.repository.SectionEvaluationConfigRepository;
import com.red_escuela.backend.evaluation.specialist.GradePublicationInboxReader;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class PendingEvaluationApprovalCounter {

    private final SectionEvaluationConfigRepository configRepository;
    private final GradePublicationInboxReader gradePublicationInboxReader;

    public PendingEvaluationApprovalCounter(SectionEvaluationConfigRepository configRepository,
                                            GradePublicationInboxReader gradePublicationInboxReader) {
        this.configRepository = configRepository;
        this.gradePublicationInboxReader = gradePublicationInboxReader;
    }

    public long countConfigurationsAwaitingApproval() {
        return configRepository.countByStatusAndSubjectSectionIsNotNull(SectionEvaluationConfigStatus.PENDING_APPROVAL);
    }

    public long countGradesAwaitingPublication() {
        GradePublicationInboxSummary summary = gradePublicationInboxReader.summary();
        return summary.enabled() ? summary.pendingCount() : 0;
    }
}
