package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.GradingRuleSetAssignmentPort;
import com.red_escuela.backend.academicstructure.api.SectionEvaluationFitPort;
import com.red_escuela.backend.academicstructure.domain.EvaluationSchemeShape;
import com.red_escuela.backend.academicstructure.domain.GradingRuleSetAssignmentBlockReason;
import com.red_escuela.backend.academicstructure.dto.SubjectGradingRuleSetAssignmentItem;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectStatus;
import com.red_escuela.backend.academicstructure.repository.SubjectRepository;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SubjectGradingRuleSetAssessor {

    private final SubjectRepository subjectRepository;
    private final GradingRuleSetAssignmentPort gradingRuleSetPort;
    private final SectionEvaluationFitPort evaluationFitPort;

    public SubjectGradingRuleSetAssessor(SubjectRepository subjectRepository, GradingRuleSetAssignmentPort gradingRuleSetPort,
                                         SectionEvaluationFitPort evaluationFitPort) {
        this.subjectRepository = subjectRepository;
        this.gradingRuleSetPort = gradingRuleSetPort;
        this.evaluationFitPort = evaluationFitPort;
    }

    @Transactional(readOnly = true)
    public void requireAssignable(Long gradingRuleSetId) {
        if (gradingRuleSetId != null) {
            gradingRuleSetPort.requireAssignable(gradingRuleSetId);
        }
    }

    @Transactional(readOnly = true)
    public SubjectGradingRuleSetAssignmentItem assess(Long subjectId, Long gradingRuleSetId) {
        Optional<Subject> found = subjectRepository.findById(subjectId);
        if (found.isEmpty()) {
            return SubjectGradingRuleSetAssignmentItem.notFound(subjectId);
        }
        Subject subject = found.get();
        return blockReasonOf(subject, gradingRuleSetId)
                .map(reason -> SubjectGradingRuleSetAssignmentItem.blocked(subject, reason))
                .orElseGet(() -> SubjectGradingRuleSetAssignmentItem.assignable(subject));
    }

    private Optional<GradingRuleSetAssignmentBlockReason> blockReasonOf(Subject subject, Long gradingRuleSetId) {
        if (subject.getStatus() == SubjectStatus.PENDING_APPROVAL) {
            return Optional.of(GradingRuleSetAssignmentBlockReason.SUBJECT_UNDER_REVIEW);
        }
        if (Objects.equals(gradingRuleSetId, subject.getGradingRuleSetId())) {
            return Optional.of(GradingRuleSetAssignmentBlockReason.RULE_SET_ALREADY_ASSIGNED);
        }
        if (gradingRuleSetId != null && !fitsEvaluationScheme(subject, gradingRuleSetId)) {
            return Optional.of(GradingRuleSetAssignmentBlockReason.INCOMPATIBLE_SCHEME_SHAPE);
        }
        return Optional.empty();
    }

    private boolean fitsEvaluationScheme(Subject subject, Long gradingRuleSetId) {
        if (subject.getEvaluationSchemeId() == null) {
            return true;
        }
        EvaluationSchemeShape shape = evaluationFitPort.requireEvaluationSchemeShape(subject.getEvaluationSchemeId());
        return gradingRuleSetPort.fitsEvaluationShape(gradingRuleSetId, shape.examCount(), shape.courseworkCount());
    }
}
