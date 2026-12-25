package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.dto.SubjectGradingRuleSetAssignmentItem;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.repository.SubjectRepository;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SubjectGradingRuleSetAssigner {

    private final SubjectGradingRuleSetAssessor assessor;
    private final SubjectRepository subjectRepository;
    private final GradingRuleSetAssignmentAuditor auditor;

    public SubjectGradingRuleSetAssigner(SubjectGradingRuleSetAssessor assessor, SubjectRepository subjectRepository,
                                         GradingRuleSetAssignmentAuditor auditor) {
        this.assessor = assessor;
        this.subjectRepository = subjectRepository;
        this.auditor = auditor;
    }

    @Transactional
    public SubjectGradingRuleSetAssignmentItem assignToSubject(Long subjectId, Long gradingRuleSetId) {
        SubjectGradingRuleSetAssignmentItem assessment = assessor.assess(subjectId, gradingRuleSetId);
        if (!assessment.isAssignable()) {
            return assessment;
        }
        Subject subject = subjectRepository.findById(subjectId).orElseThrow();
        Long previousGradingRuleSetId = subject.getGradingRuleSetId();
        subject.setGradingRuleSetId(gradingRuleSetId);
        subjectRepository.save(subject);
        auditor.recordChange(AuditEntityType.SUBJECT, subjectId, previousGradingRuleSetId, gradingRuleSetId);
        return assessment.assigned();
    }
}
