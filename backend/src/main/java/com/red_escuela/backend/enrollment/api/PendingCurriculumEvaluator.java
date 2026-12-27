package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.academicstructure.api.PlanMappingItemView;
import com.red_escuela.backend.academicstructure.api.PrerequisiteView;
import com.red_escuela.backend.academicstructure.api.ProgramCurriculumFinder;
import com.red_escuela.backend.academicstructure.api.ProgramSubjectView;
import com.red_escuela.backend.academicstructure.api.PublishedPlanMappingFinder;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.policy.PendingCurriculumFacts;
import com.red_escuela.backend.enrollment.policy.PendingCurriculumPolicy;
import com.red_escuela.backend.enrollment.policy.PendingHistoryEntry;
import com.red_escuela.backend.enrollment.policy.PendingMappingItem;
import com.red_escuela.backend.enrollment.policy.PendingPlanSubject;
import com.red_escuela.backend.enrollment.policy.PendingSubjectView;
import com.red_escuela.backend.enrollment.policy.PrerequisiteRequirementPolicy;
import com.red_escuela.backend.enrollment.policy.PrerequisiteStanding;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@Transactional(readOnly = true)
public class PendingCurriculumEvaluator {

    private final PendingCurriculumPolicy policy = new PendingCurriculumPolicy();
    private final PrerequisiteRequirementPolicy requirementPolicy = new PrerequisiteRequirementPolicy();
    private final ProgramEnrollmentRepository programEnrollmentRepository;
    private final ProgramCurriculumFinder programCurriculumFinder;
    private final PublishedPlanMappingFinder publishedPlanMappingFinder;
    private final SubjectApprovalLookup subjectApprovalLookup;
    private final ApprovedSubjectGradesReader approvedSubjectGradesReader;

    public PendingCurriculumEvaluator(ProgramEnrollmentRepository programEnrollmentRepository,
            ProgramCurriculumFinder programCurriculumFinder, PublishedPlanMappingFinder publishedPlanMappingFinder,
            SubjectApprovalLookup subjectApprovalLookup, ApprovedSubjectGradesReader approvedSubjectGradesReader) {
        this.programEnrollmentRepository = programEnrollmentRepository;
        this.programCurriculumFinder = programCurriculumFinder;
        this.publishedPlanMappingFinder = publishedPlanMappingFinder;
        this.subjectApprovalLookup = subjectApprovalLookup;
        this.approvedSubjectGradesReader = approvedSubjectGradesReader;
    }

    public List<PendingSubjectView> evaluateCurrent(Long programEnrollmentId) {
        ProgramEnrollment enrollment = findEnrollment(programEnrollmentId);
        Long planId = enrollment.getPlan().getId();
        return policy.evaluate(factsOf(enrollment, planId, planId, false));
    }

    public List<PendingSubjectView> simulate(Long programEnrollmentId, Long targetPlanId) {
        ProgramEnrollment enrollment = findEnrollment(programEnrollmentId);
        return policy.evaluate(factsOf(enrollment, enrollment.getPlan().getId(), targetPlanId, true));
    }

    private PendingCurriculumFacts factsOf(ProgramEnrollment enrollment, Long currentPlanId, Long evaluatedPlanId,
            boolean simulation) {
        List<PendingPlanSubject> evaluatedPlan = planSubjectsOf(evaluatedPlanId);
        List<PendingPlanSubject> previousPlan = simulation ? planSubjectsOf(currentPlanId) : evaluatedPlan;
        List<PendingMappingItem> mapping = simulation ? mappingOf(currentPlanId, evaluatedPlanId) : List.of();
        List<PendingHistoryEntry> history = historyOf(enrollment, evaluatedPlan, previousPlan);
        return new PendingCurriculumFacts(evaluatedPlan, previousPlan, history, mapping, simulation);
    }

    private List<PendingPlanSubject> planSubjectsOf(Long planId) {
        List<ProgramSubjectView> entries = programCurriculumFinder.findActiveProgramSubjectsOfPlan(planId);
        Map<Long, List<PrerequisiteView>> prerequisites = programCurriculumFinder.findPrerequisitesOfPlan(planId);
        return entries.stream()
                .map(entry -> new PendingPlanSubject(entry.subjectId(), entry.subjectName(), entry.isElective(),
                        prerequisites.getOrDefault(entry.id(), List.of())))
                .toList();
    }

    private List<PendingMappingItem> mappingOf(Long fromPlanId, Long toPlanId) {
        return publishedPlanMappingFinder.findItems(fromPlanId, toPlanId).stream()
                .map(PendingCurriculumEvaluator::mappingItemOf)
                .toList();
    }

    private static PendingMappingItem mappingItemOf(PlanMappingItemView item) {
        return new PendingMappingItem(item.fromSubjectId(), item.toSubjectId(), item.kind(), item.approvalTransfer(),
                item.carryRegularity(), item.mergeRule());
    }

    private List<PendingHistoryEntry> historyOf(ProgramEnrollment enrollment, List<PendingPlanSubject> evaluatedPlan,
            List<PendingPlanSubject> previousPlan) {
        Map<Long, String> names = namesOf(enrollment, evaluatedPlan, previousPlan);
        Map<Long, SubjectStanding> history = subjectApprovalLookup.findHistory(enrollment.getId());
        return history.entrySet().stream()
                .map(entry -> new PendingHistoryEntry(entry.getKey(),
                        names.getOrDefault(entry.getKey(), "Materia " + entry.getKey()), standingOf(entry.getValue())))
                .toList();
    }

    private PrerequisiteStanding standingOf(SubjectStanding subjectStanding) {
        return requirementPolicy.standingOf(subjectStanding.courseworkStatuses(), subjectStanding.isApprovedByEquivalence());
    }

    private Map<Long, String> namesOf(ProgramEnrollment enrollment, List<PendingPlanSubject> evaluatedPlan,
            List<PendingPlanSubject> previousPlan) {
        Map<Long, String> names = new HashMap<>();
        approvedSubjectGradesReader.listApprovedSubjectGrades(enrollment.getStudent().getId(), enrollment.getId())
                .forEach(grade -> names.put(grade.subjectId(), grade.subjectName()));
        previousPlan.forEach(subject -> names.put(subject.subjectId(), subject.subjectName()));
        evaluatedPlan.forEach(subject -> names.put(subject.subjectId(), subject.subjectName()));
        return names;
    }

    private ProgramEnrollment findEnrollment(Long programEnrollmentId) {
        return programEnrollmentRepository.findById(programEnrollmentId)
                .orElseThrow(() -> new ProgramEnrollmentNotFoundException(programEnrollmentId));
    }
}
