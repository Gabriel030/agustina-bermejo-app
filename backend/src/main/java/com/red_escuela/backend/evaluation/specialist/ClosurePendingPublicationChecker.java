package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.evaluation.entity.SectionGradeItemSubmission;
import com.red_escuela.backend.evaluation.exception.CommissionClosurePendingGradePublicationException;
import com.red_escuela.backend.evaluation.repository.SectionGradeItemSubmissionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class ClosurePendingPublicationChecker {

    private final SectionGradeItemSubmissionRepository submissionRepository;

    public ClosurePendingPublicationChecker(SectionGradeItemSubmissionRepository submissionRepository) {
        this.submissionRepository = submissionRepository;
    }

    @Transactional(readOnly = true)
    public void requireNoPendingPublication(SectionKind kind, Long sectionId) {
        List<Map<String, Object>> pendingEvaluations = submissionRepository.findBySectionKindAndSectionId(kind, sectionId).stream()
                .filter(SectionGradeItemSubmission::isPending)
                .sorted(Comparator.comparing(SectionGradeItemSubmission::getGradeItemType)
                        .thenComparing(SectionGradeItemSubmission::getSequenceNumber))
                .map(this::describe)
                .toList();
        if (!pendingEvaluations.isEmpty()) {
            throw new CommissionClosurePendingGradePublicationException(sectionId, pendingEvaluations);
        }
    }

    private Map<String, Object> describe(SectionGradeItemSubmission submission) {
        return Map.of("gradeType", submission.getGradeItemType().name(), "sequenceNumber", submission.getSequenceNumber());
    }
}
