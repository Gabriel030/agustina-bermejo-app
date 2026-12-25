package com.red_escuela.backend.enrollment.policy;

import com.red_escuela.backend.academicstructure.domain.CurricularTerm;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;

import java.time.LocalDate;
import java.util.List;

public record GraduationProjectionInput(
        Long programEnrollmentId, ProgramEnrollmentStatus enrollmentStatus, Integer programTotalYears,
        int closedPeriods, LocalDate today, int accumulatedCredits, int requiredCredits, int remainingCredits,
        int mandatoryTotal, int mandatoryApproved, int approvedSubjects, boolean planChangedAfterEnrollment,
        boolean hasCorequisites, List<ProjectionSubject> subjects, List<ProjectionElectiveGroup> electiveGroups,
        int courseworkCredits) {

    public GraduationProjectionInput countingSubjectsAsCredits(int courseworkSubjects) {
        int requiredSubjects = mandatoryTotal + electiveGroups.stream().mapToInt(ProjectionElectiveGroup::minRequired).sum();
        int approvedElectives = electiveGroups.stream().mapToInt(this::approvedCountedTowardsMinimumOf).sum();
        int approvedSubjectsCounted = mandatoryApproved + approvedElectives;
        int remainingSubjects = Math.max(0, requiredSubjects - approvedSubjectsCounted);
        List<ProjectionSubject> unitSubjects = subjects.stream().map(ProjectionSubject::countedAsOneCredit).toList();
        return new GraduationProjectionInput(programEnrollmentId, enrollmentStatus, programTotalYears, closedPeriods,
                today, approvedSubjectsCounted, requiredSubjects, remainingSubjects, mandatoryTotal, mandatoryApproved,
                approvedSubjects, planChangedAfterEnrollment, hasCorequisites, unitSubjects, electiveGroups,
                courseworkSubjects);
    }

    private int approvedCountedTowardsMinimumOf(ProjectionElectiveGroup group) {
        long approved = subjects.stream()
                .filter(subject -> group.electiveGroupId().equals(subject.electiveGroupId()))
                .filter(subject -> subject.state() == CurriculumSubjectState.APPROVED)
                .count();
        return (int) Math.min(approved, group.minRequired());
    }

    public record ProjectionSubject(
            Long subjectId, int credits, Integer curricularYear, CurricularTerm curricularTerm, Long electiveGroupId,
            CurriculumSubjectState state, List<Long> unmetPrerequisiteSubjectIds) {

        public ProjectionSubject countedAsOneCredit() {
            return new ProjectionSubject(subjectId, 1, curricularYear, curricularTerm, electiveGroupId, state,
                    unmetPrerequisiteSubjectIds);
        }
    }

    public record ProjectionElectiveGroup(Long electiveGroupId, int minRequired, Integer maxAllowed, boolean fulfilled) {
    }
}
