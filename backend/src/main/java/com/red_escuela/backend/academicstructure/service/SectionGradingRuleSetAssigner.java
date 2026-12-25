package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.SectionClosureGuard;
import com.red_escuela.backend.academicstructure.api.SectionFinder;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.dto.GradingRuleSetAssignmentResponse;
import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectSectionRepository;
import com.red_escuela.backend.academicstructure.repository.SubjectSectionRepository;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SectionGradingRuleSetAssigner {

    private final SectionFinder sectionFinder;
    private final SectionClosureGuard closureGuard;
    private final SubjectSectionRepository programSectionRepository;
    private final CourseSubjectSectionRepository courseSectionRepository;
    private final GradingRuleSetFitChecker fitChecker;
    private final GradingRuleSetAssignmentAuditor auditor;

    public SectionGradingRuleSetAssigner(SectionFinder sectionFinder, SectionClosureGuard closureGuard,
                                         SubjectSectionRepository programSectionRepository,
                                         CourseSubjectSectionRepository courseSectionRepository,
                                         GradingRuleSetFitChecker fitChecker, GradingRuleSetAssignmentAuditor auditor) {
        this.sectionFinder = sectionFinder;
        this.closureGuard = closureGuard;
        this.programSectionRepository = programSectionRepository;
        this.courseSectionRepository = courseSectionRepository;
        this.fitChecker = fitChecker;
        this.auditor = auditor;
    }

    @Transactional
    public GradingRuleSetAssignmentResponse assignToSection(SectionKind kind, Long sectionId, Long gradingRuleSetId) {
        closureGuard.requireNotClosed(kind, sectionId);
        return switch (kind) {
            case PROGRAM -> assignToProgramSection(sectionId, gradingRuleSetId);
            case COURSE -> assignToCourseSection(sectionId, gradingRuleSetId);
        };
    }

    private GradingRuleSetAssignmentResponse assignToProgramSection(Long sectionId, Long gradingRuleSetId) {
        SubjectSection section = sectionFinder.findProgramSectionEntity(sectionId);
        Long previousGradingRuleSetId = section.getGradingRuleSetId();
        if (gradingRuleSetId != null) {
            fitChecker.requireAssignableAndFitting(section.effectiveEvaluationSchemeId(), gradingRuleSetId);
        }
        section.setGradingRuleSetId(gradingRuleSetId);
        programSectionRepository.save(section);
        auditor.recordChange(AuditEntityType.PROGRAM_SECTION, sectionId, previousGradingRuleSetId, gradingRuleSetId);
        return new GradingRuleSetAssignmentResponse(sectionId, gradingRuleSetId, previousGradingRuleSetId);
    }

    private GradingRuleSetAssignmentResponse assignToCourseSection(Long sectionId, Long gradingRuleSetId) {
        CourseSubjectSection section = sectionFinder.findCourseSectionEntity(sectionId);
        Long previousGradingRuleSetId = section.getGradingRuleSetId();
        if (gradingRuleSetId != null) {
            fitChecker.requireAssignableAndFitting(section.effectiveEvaluationSchemeId(), gradingRuleSetId);
        }
        section.setGradingRuleSetId(gradingRuleSetId);
        courseSectionRepository.save(section);
        auditor.recordChange(AuditEntityType.COURSE_SECTION, sectionId, previousGradingRuleSetId, gradingRuleSetId);
        return new GradingRuleSetAssignmentResponse(sectionId, gradingRuleSetId, previousGradingRuleSetId);
    }
}
