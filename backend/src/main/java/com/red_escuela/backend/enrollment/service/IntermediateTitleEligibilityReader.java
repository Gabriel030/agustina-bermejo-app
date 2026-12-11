package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.api.IntermediateTitleFinder;
import com.red_escuela.backend.academicstructure.api.IntermediateTitleView;
import com.red_escuela.backend.academicstructure.api.ProgramCurriculumFinder;
import com.red_escuela.backend.academicstructure.api.ProgramSubjectView;
import com.red_escuela.backend.enrollment.api.CourseworkEntry;
import com.red_escuela.backend.enrollment.api.IntermediateTitleEligibilityView;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentNotFoundException;
import com.red_escuela.backend.enrollment.api.SubjectApprovalLookup;
import com.red_escuela.backend.enrollment.api.SubjectStanding;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.policy.IntermediateTitleEligibility;
import com.red_escuela.backend.enrollment.policy.IntermediateTitleEligibilityPolicy;
import com.red_escuela.backend.enrollment.policy.IntermediateTitleRequirement;
import com.red_escuela.backend.enrollment.policy.PlanEntryApproval;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

@Component
@Transactional(readOnly = true)
public class IntermediateTitleEligibilityReader {

    private final IntermediateTitleEligibilityPolicy policy = new IntermediateTitleEligibilityPolicy();
    private final ProgramEnrollmentRepository programEnrollmentRepository;
    private final ProgramCurriculumFinder programCurriculumFinder;
    private final IntermediateTitleFinder intermediateTitleFinder;
    private final SubjectApprovalLookup subjectApprovalLookup;

    public IntermediateTitleEligibilityReader(ProgramEnrollmentRepository programEnrollmentRepository,
                                              ProgramCurriculumFinder programCurriculumFinder,
                                              IntermediateTitleFinder intermediateTitleFinder,
                                              SubjectApprovalLookup subjectApprovalLookup) {
        this.programEnrollmentRepository = programEnrollmentRepository;
        this.programCurriculumFinder = programCurriculumFinder;
        this.intermediateTitleFinder = intermediateTitleFinder;
        this.subjectApprovalLookup = subjectApprovalLookup;
    }

    public IntermediateTitleEligibilityView read(Long programEnrollmentId) {
        return readOf(findEnrollment(programEnrollmentId));
    }

    public IntermediateTitleEligibilityView readOwn(Long studentId, Long programEnrollmentId) {
        ProgramEnrollment enrollment = findEnrollment(programEnrollmentId);
        if (!enrollment.getStudent().getId().equals(studentId)) {
            throw new ProgramEnrollmentNotFoundException(programEnrollmentId);
        }
        return readOf(enrollment);
    }

    private ProgramEnrollment findEnrollment(Long programEnrollmentId) {
        return programEnrollmentRepository.findById(programEnrollmentId)
                .orElseThrow(() -> new ProgramEnrollmentNotFoundException(programEnrollmentId));
    }

    private IntermediateTitleEligibilityView readOf(ProgramEnrollment enrollment) {
        Long planId = enrollment.getPlan().getId();
        List<IntermediateTitleView> titles = intermediateTitleFinder.findActiveOfPlan(planId);
        if (titles.isEmpty()) {
            return new IntermediateTitleEligibilityView(enrollment.getId(), planId, List.of());
        }
        List<PlanEntryApproval> planEntries = approvalsOf(enrollment.getId(), planId);
        List<IntermediateTitleEligibilityView.TitleEligibility> evaluated = titles.stream()
                .map(title -> toView(policy.evaluate(requirementOf(title), planEntries)))
                .toList();
        return new IntermediateTitleEligibilityView(enrollment.getId(), planId, evaluated);
    }

    private List<PlanEntryApproval> approvalsOf(Long programEnrollmentId, Long planId) {
        List<ProgramSubjectView> entries = programCurriculumFinder.findActiveProgramSubjectsOfPlan(planId);
        List<Long> subjectIds = entries.stream().map(ProgramSubjectView::subjectId).distinct().toList();
        Map<Long, SubjectStanding> standings = subjectApprovalLookup
                .findStandings(List.of(programEnrollmentId), subjectIds, List.of(EnrollmentStatus.APPROVED))
                .getOrDefault(programEnrollmentId, Map.of());
        return entries.stream()
                .map(entry -> {
                    SubjectStanding standing = standings.getOrDefault(entry.subjectId(), SubjectStanding.NONE);
                    return new PlanEntryApproval(entry.id(), entry.subjectId(), entry.subjectName(),
                            entry.credits() == null ? 0 : entry.credits(), standing.isApproved(), approvedOn(standing));
                })
                .toList();
    }

    private LocalDate approvedOn(SubjectStanding standing) {
        Stream<LocalDate> courseworkDates = standing.coursework().stream()
                .filter(entry -> entry.status() == EnrollmentStatus.APPROVED)
                .map(CourseworkEntry::finalScoreDate);
        Stream<LocalDate> equivalenceDate = standing.isApprovedByEquivalence()
                ? Stream.of(standing.equivalence().recognizedOn()) : Stream.empty();
        return Stream.concat(courseworkDates, equivalenceDate)
                .filter(Objects::nonNull)
                .min(LocalDate::compareTo)
                .orElse(null);
    }

    private IntermediateTitleEligibilityView.TitleEligibility toView(IntermediateTitleEligibility result) {
        List<IntermediateTitleEligibilityView.MissingSubject> missing = result.missingSubjects().stream()
                .map(entry -> new IntermediateTitleEligibilityView.MissingSubject(entry.programSubjectId(),
                        entry.subjectId(), entry.subjectName(), entry.credits()))
                .toList();
        return new IntermediateTitleEligibilityView.TitleEligibility(result.titleId(), result.name(),
                result.validFrom(), result.validTo(), result.minCredits(), result.eligible(), result.eligibleSince(),
                missing, result.accumulatedCredits(), result.missingCredits());
    }

    private IntermediateTitleRequirement requirementOf(IntermediateTitleView title) {
        return new IntermediateTitleRequirement(title.id(), title.name(), title.validFrom(), title.validTo(),
                title.minCredits(), title.programSubjectIds());
    }
}
