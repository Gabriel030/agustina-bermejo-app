package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.dto.GradingRuleSetAssignmentResponse;
import com.red_escuela.backend.academicstructure.entity.CourseSubject;
import com.red_escuela.backend.academicstructure.exception.CourseSubjectNotFoundException;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectRepository;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CourseSubjectGradingRuleSetAssigner {

    private final CourseSubjectRepository courseSubjectRepository;
    private final GradingRuleSetFitChecker fitChecker;
    private final GradingRuleSetAssignmentAuditor auditor;

    public CourseSubjectGradingRuleSetAssigner(CourseSubjectRepository courseSubjectRepository,
                                               GradingRuleSetFitChecker fitChecker, GradingRuleSetAssignmentAuditor auditor) {
        this.courseSubjectRepository = courseSubjectRepository;
        this.fitChecker = fitChecker;
        this.auditor = auditor;
    }

    @Transactional
    public GradingRuleSetAssignmentResponse assignToCourseSubject(Long courseSubjectId, Long gradingRuleSetId) {
        CourseSubject courseSubject = courseSubjectRepository.findById(courseSubjectId)
                .orElseThrow(() -> new CourseSubjectNotFoundException(courseSubjectId));
        Long previousGradingRuleSetId = courseSubject.getGradingRuleSetId();
        if (gradingRuleSetId != null) {
            fitChecker.requireAssignableAndFitting(courseSubject.getEvaluationSchemeId(), gradingRuleSetId);
        }
        courseSubject.setGradingRuleSetId(gradingRuleSetId);
        courseSubjectRepository.save(courseSubject);
        auditor.recordChange(AuditEntityType.COURSE_SUBJECT, courseSubjectId, previousGradingRuleSetId, gradingRuleSetId);
        return new GradingRuleSetAssignmentResponse(courseSubjectId, gradingRuleSetId, previousGradingRuleSetId);
    }
}
