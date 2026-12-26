package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.academicstructure.api.AcademicOfferingFinder;
import com.red_escuela.backend.academicstructure.api.ElectiveGroupRequirementView;
import com.red_escuela.backend.academicstructure.api.ProgramCurriculumFinder;
import com.red_escuela.backend.academicstructure.api.ProgramSubjectView;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentNotFoundException;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.SubjectSectionEnrollmentRepository;
import com.red_escuela.backend.shared.domain.Grade;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
@Transactional(readOnly = true)
public class ProgramProgressReader {

    private final ProgramEnrollmentRepository programEnrollmentRepository;
    private final SubjectSectionEnrollmentRepository subjectSectionEnrollmentRepository;
    private final ProgramCurriculumFinder programCurriculumFinder;
    private final SubjectApprovalLookup subjectApprovalLookup;
    private final AcademicOfferingFinder academicOfferingFinder;

    public ProgramProgressReader(ProgramEnrollmentRepository programEnrollmentRepository,
            SubjectSectionEnrollmentRepository subjectSectionEnrollmentRepository,
            ProgramCurriculumFinder programCurriculumFinder, SubjectApprovalLookup subjectApprovalLookup,
            AcademicOfferingFinder academicOfferingFinder) {
        this.academicOfferingFinder = academicOfferingFinder;
        this.subjectApprovalLookup = subjectApprovalLookup;
        this.programEnrollmentRepository = programEnrollmentRepository;
        this.subjectSectionEnrollmentRepository = subjectSectionEnrollmentRepository;
        this.programCurriculumFinder = programCurriculumFinder;
    }

    public ProgramProgressView calculateProgress(Long programEnrollmentId) {
        return calculateProgress(programEnrollmentId, UnaryOperator.identity());
    }

    public boolean wouldBeEligibleToComplete(Long programEnrollmentId, Long subjectId, boolean excludedFromGraduation) {
        UnaryOperator<ProgramSubjectView> withRequestedOption = view -> view.subjectId().equals(subjectId)
                ? view.withExcludedFromGraduation(excludedFromGraduation)
                : view;
        return calculateProgress(programEnrollmentId, withRequestedOption).eligibleToComplete();
    }

    private ProgramProgressView calculateProgress(Long programEnrollmentId, UnaryOperator<ProgramSubjectView> adjustment) {
        ProgramEnrollment enrollment = findOrThrow(programEnrollmentId);
        Program program = enrollment.getProgram();
        CurriculumPlan plan = enrollment.getPlan();

        List<ProgramSubjectView> entries = graduationEntriesOf(plan.getId(), adjustment);
        Map<Long, SubjectStanding> standings = standingsOf(programEnrollmentId, entries, List.of(EnrollmentStatus.APPROVED));
        Set<Long> approvedSubjectIds = subjectIdsMatching(standings, SubjectStanding::isApproved);
        List<ProgramSubjectView> approved = entriesOfSubjects(entries, approvedSubjectIds);

        List<String> pendingMandatory = entries.stream()
                .filter(entry -> !entry.isElective() && !approvedSubjectIds.contains(entry.subjectId()))
                .map(ProgramSubjectView::subjectName)
                .toList();

        int accumulatedCredits = approved.stream().mapToInt(ProgramSubjectView::credits).sum();
        int requiredCredits = plan.getTotalCreditsRequired();

        List<ElectiveGroupProgressView> electiveGroups = programCurriculumFinder
                .findElectiveGroupRequirements(program.getId()).stream()
                .map(group -> toGroupProgress(group, approved))
                .toList();

        boolean eligibleToComplete = !entries.isEmpty()
                && pendingMandatory.isEmpty()
                && (!plan.isUsesCredits() || accumulatedCredits >= requiredCredits)
                && electiveGroups.stream().allMatch(ElectiveGroupProgressView::fulfilled);

        List<Grade> approvedScores = approved.stream()
                .filter(ProgramSubjectView::countsInAverage)
                .map(entry -> standings.get(entry.subjectId()).approvedScore())
                .filter(Objects::nonNull)
                .toList();

        return new ProgramProgressView(
                enrollment.getId(), accumulatedCredits, requiredCredits, pendingMandatory, electiveGroups,
                eligibleToComplete, hasActiveCoursework(programEnrollmentId), Grade.average(approvedScores).orElse(null),
                plan.isUsesCredits());
    }

    public boolean hasOnlyFinalExamsLeft(Long programEnrollmentId) {
        ProgramEnrollment enrollment = findOrThrow(programEnrollmentId);
        Program program = enrollment.getProgram();
        CurriculumPlan plan = enrollment.getPlan();
        List<ProgramSubjectView> entries = graduationEntriesOf(plan.getId());
        if (entries.isEmpty()
                || subjectSectionEnrollmentRepository.existsByProgramEnrollmentIdAndStatusIn(
                        programEnrollmentId, EnrollmentStatus.attending())) {
            return false;
        }
        Set<Long> coursedSubjectIds = subjectIdsMatching(
                standingsOf(programEnrollmentId, entries, EnrollmentStatus.coursePassed()),
                SubjectStanding::isApprovedOrRegular);
        List<ProgramSubjectView> coursed = entriesOfSubjects(entries, coursedSubjectIds);
        boolean mandatoryPending = entries.stream()
                .anyMatch(entry -> !entry.isElective() && !coursedSubjectIds.contains(entry.subjectId()));
        int coursedCredits = coursed.stream().mapToInt(ProgramSubjectView::credits).sum();
        boolean electiveGroupsMet = programCurriculumFinder.findElectiveGroupRequirements(program.getId()).stream()
                .allMatch(group -> countElectivesOfGroup(coursed, group) >= group.minRequired());
        boolean creditsMet = !plan.isUsesCredits()
                || (plan.getTotalCreditsRequired() > 0 && coursedCredits >= plan.getTotalCreditsRequired());
        return !coursed.isEmpty() && !mandatoryPending && creditsMet && electiveGroupsMet;
    }

    public boolean hasActiveCoursework(Long programEnrollmentId) {
        return subjectSectionEnrollmentRepository.existsByProgramEnrollmentIdAndStatusIn(
                programEnrollmentId,
                EnrollmentStatus.occupyingSeat());
    }

    public List<ProgramSubjectView> listApprovedSubjects(Long programEnrollmentId) {
        return listApprovedSubjectsWithSource(programEnrollmentId).stream()
                .filter(view -> !view.keptOutOfPlan())
                .map(ApprovedSubjectView::subject)
                .toList();
    }

    public List<ApprovedSubjectView> listApprovedSubjectsWithSource(Long programEnrollmentId) {
        ProgramEnrollment enrollment = findOrThrow(programEnrollmentId);
        List<ProgramSubjectView> planEntries = programCurriculumFinder.findActiveProgramSubjectsOfPlan(enrollment.getPlan().getId());
        List<ProgramSubjectView> entries = planEntries.stream().filter(ProgramSubjectView::countsTowardGraduation).toList();
        Map<Long, SubjectStanding> standings = standingsOf(programEnrollmentId, entries, List.of(EnrollmentStatus.APPROVED));
        List<ApprovedSubjectView> inPlan = entries.stream()
                .filter(entry -> standings.getOrDefault(entry.subjectId(), SubjectStanding.NONE).isApproved())
                .map(entry -> ApprovedSubjectView.inPlan(entry, standings.get(entry.subjectId()).approvalSource()))
                .toList();
        Set<Long> planSubjectIds = planEntries.stream().map(ProgramSubjectView::subjectId).collect(Collectors.toSet());
        return Stream.concat(inPlan.stream(), listKeptOutOfPlan(programEnrollmentId, planSubjectIds).stream()).toList();
    }

    private List<ApprovedSubjectView> listKeptOutOfPlan(Long programEnrollmentId, Set<Long> planSubjectIds) {
        return subjectApprovalLookup.findHistory(programEnrollmentId).entrySet().stream()
                .filter(entry -> !planSubjectIds.contains(entry.getKey()) && entry.getValue().isApproved())
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> ApprovedSubjectView.keptOutOfPlan(entry.getKey(),
                        academicOfferingFinder.findSubject(entry.getKey()).name(), entry.getValue().approvalSource()))
                .toList();
    }

    private ElectiveGroupProgressView toGroupProgress(ElectiveGroupRequirementView group, List<ProgramSubjectView> approved) {
        long approvedCount = countElectivesOfGroup(approved, group);
        return new ElectiveGroupProgressView(
                group.electiveGroupId(), group.name(),
                (int) approvedCount, group.minRequired(), group.maxAllowed(), approvedCount >= group.minRequired());
    }

    private long countElectivesOfGroup(List<ProgramSubjectView> subjects, ElectiveGroupRequirementView group) {
        return subjects.stream()
                .filter(entry -> entry.isElective() && entry.electiveGroupId().equals(group.electiveGroupId()))
                .count();
    }

    private Map<Long, SubjectStanding> standingsOf(Long programEnrollmentId, List<ProgramSubjectView> entries,
            List<EnrollmentStatus> statuses) {
        if (entries.isEmpty()) {
            return Map.of();
        }
        List<Long> subjectIds = entries.stream().map(ProgramSubjectView::subjectId).distinct().toList();
        return subjectApprovalLookup.findStandings(List.of(programEnrollmentId), subjectIds, statuses)
                .getOrDefault(programEnrollmentId, Map.of());
    }

    private Set<Long> subjectIdsMatching(Map<Long, SubjectStanding> standings, Predicate<SubjectStanding> matches) {
        return standings.entrySet().stream().filter(entry -> matches.test(entry.getValue())).map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    private List<ProgramSubjectView> entriesOfSubjects(List<ProgramSubjectView> entries, Set<Long> subjectIds) {
        return entries.stream().filter(entry -> subjectIds.contains(entry.subjectId())).toList();
    }

    private List<ProgramSubjectView> graduationEntriesOf(Long planId) {
        return graduationEntriesOf(planId, UnaryOperator.identity());
    }

    private List<ProgramSubjectView> graduationEntriesOf(Long planId, UnaryOperator<ProgramSubjectView> adjustment) {
        return programCurriculumFinder.findActiveProgramSubjectsOfPlan(planId).stream()
                .map(adjustment)
                .filter(ProgramSubjectView::countsTowardGraduation)
                .toList();
    }

    private ProgramEnrollment findOrThrow(Long id) {
        return programEnrollmentRepository.findById(id)
                .orElseThrow(() -> new ProgramEnrollmentNotFoundException(id));
    }
}
