package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.academicstructure.api.PrerequisiteView;
import com.red_escuela.backend.academicstructure.api.ProgramCurriculumFinder;
import com.red_escuela.backend.academicstructure.api.ProgramSubjectView;
import com.red_escuela.backend.academicstructure.domain.PrerequisiteMoment;
import com.red_escuela.backend.academicstructure.domain.RequirementType;
import com.red_escuela.backend.enrollment.entity.ExceptionType;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentNotFoundException;
import com.red_escuela.backend.enrollment.exception.SubjectNotInProgramPlanException;
import com.red_escuela.backend.enrollment.policy.PrerequisiteRequirementPolicy;
import com.red_escuela.backend.enrollment.policy.PrerequisiteStanding;
import com.red_escuela.backend.enrollment.repository.DirectorApprovalRequestRepository;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import com.red_escuela.backend.shared.domain.Grade;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@Transactional(readOnly = true)
public class ProgramPrerequisiteEvaluator {

    private final PrerequisiteRequirementPolicy requirementPolicy = new PrerequisiteRequirementPolicy();
    private final ProgramEnrollmentRepository programEnrollmentRepository;
    private final SubjectApprovalLookup subjectApprovalLookup;
    private final DirectorApprovalRequestRepository directorApprovalRequestRepository;
    private final ProgramCurriculumFinder programCurriculumFinder;

    public ProgramPrerequisiteEvaluator(ProgramEnrollmentRepository programEnrollmentRepository,
            SubjectApprovalLookup subjectApprovalLookup,
            DirectorApprovalRequestRepository directorApprovalRequestRepository,
            ProgramCurriculumFinder programCurriculumFinder) {
        this.programEnrollmentRepository = programEnrollmentRepository;
        this.subjectApprovalLookup = subjectApprovalLookup;
        this.directorApprovalRequestRepository = directorApprovalRequestRepository;
        this.programCurriculumFinder = programCurriculumFinder;
    }

    public List<PrerequisiteAssessment> assess(Long programEnrollmentId, Long subjectId) {
        return assess(programEnrollmentId, subjectId, null);
    }

    public List<PrerequisiteAssessment> assess(Long programEnrollmentId, Long subjectId, Long targetTermId) {
        ProgramEnrollment programEnrollment = findProgramEnrollment(programEnrollmentId);
        Long programId = programEnrollment.getProgram().getId();
        ProgramSubjectView programSubject = programCurriculumFinder.findProgramSubjectOfPlan(programEnrollment.getPlan().getId(), subjectId)
                .orElseThrow(() -> new SubjectNotInProgramPlanException(subjectId, programId));
        return assessPrerequisites(programEnrollmentId, subjectId, programSubject, targetTermId, PrerequisiteMoment.COURSE);
    }

    public boolean areAllMetOrSubjectOutsidePlan(Long programEnrollmentId, Long subjectId) {
        Long planId = findProgramEnrollment(programEnrollmentId).getPlan().getId();
        return programCurriculumFinder.findProgramSubjectOfPlan(planId, subjectId)
                .map(programSubject -> assessPrerequisites(programEnrollmentId, subjectId, programSubject, null, PrerequisiteMoment.COURSE).stream()
                        .allMatch(PrerequisiteAssessment::met))
                .orElse(true);
    }

    public boolean areAllMetAtOrSubjectOutsidePlan(Long programEnrollmentId, Long subjectId, PrerequisiteMoment moment) {
        return findUnmetAtOrEmptyOutsidePlan(programEnrollmentId, subjectId, moment).isEmpty();
    }

    public List<PrerequisiteAssessment> findUnmetAtOrEmptyOutsidePlan(
            Long programEnrollmentId, Long subjectId, PrerequisiteMoment moment) {
        Long planId = findProgramEnrollment(programEnrollmentId).getPlan().getId();
        return programCurriculumFinder.findProgramSubjectOfPlan(planId, subjectId)
                .map(programSubject -> assessPrerequisites(programEnrollmentId, subjectId, programSubject, null, moment).stream()
                        .filter(assessment -> !assessment.met())
                        .toList())
                .orElse(List.of());
    }

    private ProgramEnrollment findProgramEnrollment(Long programEnrollmentId) {
        return programEnrollmentRepository.findById(programEnrollmentId)
                .orElseThrow(() -> new ProgramEnrollmentNotFoundException(programEnrollmentId));
    }

    private List<PrerequisiteAssessment> assessPrerequisites(
            Long programEnrollmentId, Long subjectId, ProgramSubjectView programSubject, Long targetTermId,
            PrerequisiteMoment moment) {
        boolean waived = directorApprovalRequestRepository.hasApproved(
                programEnrollmentId, subjectId, ExceptionType.PREREQUISITE_WAIVER);
        List<PrerequisiteView> prerequisites = programCurriculumFinder.findPrerequisites(programSubject.id());
        Map<Long, SubjectStanding> standings = waived ? Map.of() : standingsOf(programEnrollmentId, prerequisites, targetTermId);
        return prerequisites.stream()
                .map(prerequisite -> {
                    if (waived) {
                        return assessment(prerequisite, PrerequisiteStanding.WAIVED, null, moment);
                    }
                    SubjectStanding subjectStanding = standings.getOrDefault(
                            prerequisite.prerequisiteSubjectId(), SubjectStanding.NONE);
                    PrerequisiteStanding standing = requirementPolicy.standingOf(
                            subjectStanding.courseworkStatuses(), subjectStanding.isApprovedByEquivalence());
                    return assessment(prerequisite, standing, subjectStanding.scoreForPrerequisiteCheck(), moment);
                })
                .toList();
    }

    private Map<Long, SubjectStanding> standingsOf(Long programEnrollmentId, List<PrerequisiteView> prerequisites,
            Long targetTermId) {
        Set<Long> prerequisiteSubjectIds = prerequisites.stream().map(PrerequisiteView::prerequisiteSubjectId)
                .collect(Collectors.toSet());
        Map<Long, Map<Long, SubjectStanding>> standings = targetTermId == null
                ? subjectApprovalLookup.findStandings(List.of(programEnrollmentId), prerequisiteSubjectIds,
                        requirementPolicy.relevantStatuses())
                : subjectApprovalLookup.findStandings(List.of(programEnrollmentId), prerequisiteSubjectIds,
                        requirementPolicy.relevantStatuses(), targetTermId);
        return standings.getOrDefault(programEnrollmentId, Map.of());
    }

    private PrerequisiteAssessment assessment(PrerequisiteView prerequisite, PrerequisiteStanding standing,
            Grade approvedScore, PrerequisiteMoment moment) {
        RequirementType requirementType = prerequisite.requirementAt(moment);
        Grade minGradeApplied = moment == PrerequisiteMoment.PROMOTION ? null : prerequisite.minGrade();
        return new PrerequisiteAssessment(prerequisite.prerequisiteSubjectId(), prerequisite.prerequisiteSubjectName(),
                requirementType, standing,
                requirementPolicy.isMet(requirementType, standing, minGradeApplied, approvedScore),
                prerequisite.minGrade(), approvedScore);
    }
}
