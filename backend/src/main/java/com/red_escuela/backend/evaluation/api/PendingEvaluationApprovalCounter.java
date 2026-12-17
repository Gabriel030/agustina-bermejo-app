package com.red_escuela.backend.evaluation.api;

import com.red_escuela.backend.evaluation.entity.SectionEvaluationConfigStatus;
import com.red_escuela.backend.evaluation.repository.SectionEvaluationConfigRepository;
import com.red_escuela.backend.evaluation.repository.GradePublicationInboxRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class PendingEvaluationApprovalCounter {

    private final SectionEvaluationConfigRepository configRepository;
    private final GradePublicationInboxRepository gradePublicationInboxRepository;

    public PendingEvaluationApprovalCounter(SectionEvaluationConfigRepository configRepository,
                                            GradePublicationInboxRepository gradePublicationInboxRepository) {
        this.configRepository = configRepository;
        this.gradePublicationInboxRepository = gradePublicationInboxRepository;
    }

    public long countConfigurationsAwaitingApproval() {
        return configRepository.countByStatusAndSubjectSectionIsNotNull(SectionEvaluationConfigStatus.PENDING_APPROVAL);
    }

    public long countGradesAwaitingPublication() {
        return gradePublicationInboxRepository.countPending();
    }
}
