package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.EvaluationSchemeShape;
import com.red_escuela.backend.academicstructure.dto.SubjectEvaluationAssignmentItem;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.repository.SubjectRepository;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SubjectEvaluationSchemeAssigner {

    private final SubjectEvaluationSchemeAssignmentAssessor assessor;
    private final SubjectRepository subjectRepository;
    private final AuditTrail auditTrail;
    private final SubjectEvaluationSchemeAssignmentMetrics metrics;

    public SubjectEvaluationSchemeAssigner(SubjectEvaluationSchemeAssignmentAssessor assessor,
                                           SubjectRepository subjectRepository, AuditTrail auditTrail,
                                           SubjectEvaluationSchemeAssignmentMetrics metrics) {
        this.assessor = assessor;
        this.subjectRepository = subjectRepository;
        this.auditTrail = auditTrail;
        this.metrics = metrics;
    }

    public EvaluationSchemeShape requireSchemeShape(Long evaluationSchemeId) {
        return assessor.requireSchemeShape(evaluationSchemeId);
    }

    @Transactional
    public SubjectEvaluationAssignmentItem assignToSubject(Long subjectId, Long evaluationSchemeId, EvaluationSchemeShape shape) {
        SubjectEvaluationAssignmentItem assessment = assessor.assess(subjectId, evaluationSchemeId, shape);
        if (!assessment.isAssignable()) {
            metrics.countOutcome(assessment);
            return assessment;
        }
        Subject subject = subjectRepository.findById(subjectId).orElseThrow();
        Long previousSchemeId = subject.getEvaluationSchemeId();
        subject.setEvaluationSchemeId(evaluationSchemeId);
        subjectRepository.save(subject);
        auditTrail.record(new AuditRecord(AuditAction.SUBJECT_EVALUATION_SCHEME_CHANGED, AuditEntityType.SUBJECT, subjectId,
                snapshotOf(previousSchemeId), snapshotOf(evaluationSchemeId), null));
        SubjectEvaluationAssignmentItem assigned = assessment.assigned();
        metrics.countOutcome(assigned);
        return assigned;
    }

    private String snapshotOf(Long evaluationSchemeId) {
        return "{\"evaluationSchemeId\":" + evaluationSchemeId + "}";
    }
}
