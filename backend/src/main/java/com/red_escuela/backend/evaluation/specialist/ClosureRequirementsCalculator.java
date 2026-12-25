package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.SectionFinder;
import com.red_escuela.backend.academicstructure.api.SectionTermEndFinder;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.attendance.api.SectionFreeByAbsencesFinder;
import com.red_escuela.backend.enrollment.api.PrerequisiteBatchQuery;
import com.red_escuela.backend.enrollment.api.PrerequisiteBatchResult;
import com.red_escuela.backend.enrollment.api.ProgramPrerequisiteBatchEvaluator;
import com.red_escuela.backend.enrollment.api.SectionEnrollmentFinder;
import com.red_escuela.backend.enrollment.api.StudentDocumentsStanding;
import com.red_escuela.backend.enrollment.api.StudentRequiredDocumentsFinder;
import com.red_escuela.backend.enrollment.entity.CourseSubjectSectionEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.FinalGradeType;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.evaluation.api.PaymentsStanding;
import com.red_escuela.backend.evaluation.api.StudentPaymentsStandingPort;
import com.red_escuela.backend.evaluation.domain.AppliedGradingRule;
import com.red_escuela.backend.evaluation.domain.ClosureAlert;
import com.red_escuela.backend.evaluation.domain.GradingRuleDecision;
import com.red_escuela.backend.evaluation.domain.ResolvedGradingRuleSet;
import com.red_escuela.backend.evaluation.domain.ClosureStudentAssessment;
import com.red_escuela.backend.evaluation.domain.CourseworkOutcome;
import com.red_escuela.backend.evaluation.domain.ApprovalRequirementContext;
import com.red_escuela.backend.evaluation.domain.RequirementGatedOutcome;
import com.red_escuela.backend.evaluation.entity.ClosureFinalCondition;
import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.evaluation.entity.GradeItem;
import com.red_escuela.backend.evaluation.policy.ClosureConditionPolicy;
import com.red_escuela.backend.evaluation.policy.CourseworkOutcomeCalculator;
import com.red_escuela.backend.evaluation.repository.GradeItemRepository;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.domain.GradeRoundingRule;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

@Service
public class ClosureRequirementsCalculator {

    private final SectionEvaluationSchemeLoader schemeLoader;
    private final GradeRoundingResolver gradeRoundingResolver;
    private final CourseworkOutcomeCalculator outcomeCalculator = new CourseworkOutcomeCalculator();
    private final ClosureConditionPolicy closureConditionPolicy = new ClosureConditionPolicy();
    private final SectionFinder sectionFinder;
    private final SectionEnrollmentFinder sectionEnrollmentFinder;
    private final SectionFreeByAbsencesFinder sectionFreeByAbsencesFinder;
    private final GradeItemRepository gradeItemRepository;
    private final PublishedGradeItemSelector publishedGradeItemSelector;
    private final ProgramPrerequisiteBatchEvaluator prerequisiteBatchEvaluator;
    private final StudentRequiredDocumentsFinder studentRequiredDocumentsFinder;
    private final StudentPaymentsStandingPort studentPaymentsStandingPort;
    private final Clock clock;
    private final ApprovalRequirementsEvaluator approvalRequirementsEvaluator;
    private final ApprovedCourseworkCountFinder courseworkCountFinder;
    private final SectionGradingRuleSetResolver ruleSetResolver;
    private final ClosureGradingRuleDecider ruleDecider;
    private final SectionTermEndFinder sectionTermEndFinder;

    public ClosureRequirementsCalculator(SectionFinder sectionFinder, SectionEnrollmentFinder sectionEnrollmentFinder,
            SectionFreeByAbsencesFinder sectionFreeByAbsencesFinder, GradeItemRepository gradeItemRepository,
            PublishedGradeItemSelector publishedGradeItemSelector,
            ProgramPrerequisiteBatchEvaluator prerequisiteBatchEvaluator,
            StudentRequiredDocumentsFinder studentRequiredDocumentsFinder,
            StudentPaymentsStandingPort studentPaymentsStandingPort, Clock clock,
            ApprovedCourseworkCountFinder courseworkCountFinder, SectionEvaluationSchemeLoader schemeLoader,
            ApprovalRequirementsEvaluator approvalRequirementsEvaluator, SectionGradingRuleSetResolver ruleSetResolver,
            ClosureGradingRuleDecider ruleDecider, SectionTermEndFinder sectionTermEndFinder,
            GradeRoundingResolver gradeRoundingResolver) {
        this.ruleSetResolver = ruleSetResolver;
        this.ruleDecider = ruleDecider;
        this.sectionTermEndFinder = sectionTermEndFinder;
        this.gradeRoundingResolver = gradeRoundingResolver;
        this.approvalRequirementsEvaluator = approvalRequirementsEvaluator;
        this.schemeLoader = schemeLoader;
        this.sectionFinder = sectionFinder;
        this.sectionEnrollmentFinder = sectionEnrollmentFinder;
        this.sectionFreeByAbsencesFinder = sectionFreeByAbsencesFinder;
        this.gradeItemRepository = gradeItemRepository;
        this.publishedGradeItemSelector = publishedGradeItemSelector;
        this.prerequisiteBatchEvaluator = prerequisiteBatchEvaluator;
        this.studentRequiredDocumentsFinder = studentRequiredDocumentsFinder;
        this.studentPaymentsStandingPort = studentPaymentsStandingPort;
        this.clock = clock;
        this.courseworkCountFinder = courseworkCountFinder;
    }

    @Transactional(readOnly = true)
    public List<ClosureStudentAssessment> calculate(SectionKind kind, Long sectionId) {
        return kind == SectionKind.PROGRAM ? calculateProgramSection(sectionId) : calculateCourseSection(sectionId);
    }

    private List<ClosureStudentAssessment> calculateProgramSection(Long sectionId) {
        SubjectSection section = sectionFinder.findProgramSectionEntity(sectionId);
        List<SubjectSectionEnrollment> enrollments = sectionEnrollmentFinder.findMembersWithStudentInProgramSection(sectionId);
        List<Long> enrollmentIds = enrollments.stream().map(SubjectSectionEnrollment::getId).toList();
        Map<Long, List<GradeItem>> items = groupByEnrollment(
                enrollmentIds.isEmpty() ? List.of() : gradeItemRepository.findByProgramSubjectSectionEnrollmentIdIn(enrollmentIds),
                item -> item.getProgramSubjectSectionEnrollment().getId());
        Set<Long> free = sectionFreeByAbsencesFinder.findProgramEnrollmentIdsFreeByAbsences(sectionId, section.getMaxAbsenceRate());
        Map<Long, PrerequisiteBatchResult> prerequisites = prerequisiteBatchEvaluator.assessAll(enrollments.stream()
                .map(enrollment -> new PrerequisiteBatchQuery(
                        enrollment.getId(), enrollment.getProgramEnrollment().getId(), enrollment.subjectId()))
                .toList());
        List<EnrollmentRow> rows = enrollments.stream()
                .map(enrollment -> new EnrollmentRow(enrollment.getId(), enrollment.getStudent().getId(),
                        enrollment.getStatus(), enrollment.getFinalGradeType(), enrollment.isPromotionExpired()))
                .toList();
        return assess(rows, SectionKind.PROGRAM, sectionId, schemeLoader.ofProgramSection(section),
                section.getSubject().getMaxFinalExamAttempts(), items, free, prerequisites,
                resolveRuleSet(SectionKind.PROGRAM, sectionId, section.effectiveGradingRuleSetId()),
                gradeRoundingResolver.ofProgramSection(section));
    }

    private List<ClosureStudentAssessment> calculateCourseSection(Long sectionId) {
        CourseSubjectSection section = sectionFinder.findCourseSectionEntity(sectionId);
        List<CourseSubjectSectionEnrollment> enrollments = sectionEnrollmentFinder.findMembersWithStudentInCourseSection(sectionId);
        List<Long> enrollmentIds = enrollments.stream().map(CourseSubjectSectionEnrollment::getId).toList();
        Map<Long, List<GradeItem>> items = groupByEnrollment(
                enrollmentIds.isEmpty() ? List.of() : gradeItemRepository.findByCourseSubjectSectionEnrollmentIdIn(enrollmentIds),
                item -> item.getCourseSubjectSectionEnrollment().getId());
        Set<Long> free = sectionFreeByAbsencesFinder.findCourseEnrollmentIdsFreeByAbsences(sectionId, section.getMaxAbsenceRate());
        List<EnrollmentRow> rows = enrollments.stream()
                .map(enrollment -> new EnrollmentRow(enrollment.getId(), enrollment.getStudent().getId(),
                        enrollment.getStatus(), enrollment.getFinalGradeType(), false))
                .toList();
        return assess(rows, SectionKind.COURSE, sectionId, schemeLoader.ofCourseSection(section),
                section.getCourseSubject().getMaxFinalExamAttempts(), items, free, Map.of(),
                resolveRuleSet(SectionKind.COURSE, sectionId, section.effectiveGradingRuleSetId()),
                gradeRoundingResolver.ofCourseSection(section));
    }

    private Optional<ResolvedGradingRuleSet> resolveRuleSet(SectionKind kind, Long sectionId, Long gradingRuleSetId) {
        if (gradingRuleSetId == null) {
            return Optional.empty();
        }
        return ruleSetResolver.resolve(gradingRuleSetId, sectionTermEndFinder.termStartDate(kind, sectionId));
    }

    private List<ClosureStudentAssessment> assess(List<EnrollmentRow> rows, SectionKind kind, Long sectionId,
            EvaluationScheme scheme, Integer maxFinalExamAttempts, Map<Long, List<GradeItem>> itemsByEnrollment,
            Set<Long> freeEnrollmentIds, Map<Long, PrerequisiteBatchResult> prerequisites,
            Optional<ResolvedGradingRuleSet> resolvedRules, GradeRoundingRule rounding) {
        List<Long> studentIds = rows.stream().map(EnrollmentRow::studentId).distinct().toList();
        Map<Long, PaymentsStanding> payments = studentPaymentsStandingPort.findPaymentsStanding(studentIds, LocalDate.now(clock));
        Map<Long, StudentDocumentsStanding> documents = studentRequiredDocumentsFinder.findStandingOf(studentIds);
        Map<Long, List<GradeItem>> published = publishedGradeItemSelector.selectPublishedByEnrollment(
                kind, sectionId, itemsByEnrollment);
        int courseworkCount = courseworkCountFinder.findExpectedCount(kind, sectionId);
        List<ClosureStudentAssessment> assessments = new ArrayList<>();
        for (EnrollmentRow row : rows) {
            assessments.add(assessRow(row, scheme, courseworkCount, maxFinalExamAttempts, published.getOrDefault(row.enrollmentId(), List.of()),
                    freeEnrollmentIds.contains(row.enrollmentId()), Optional.ofNullable(prerequisites.get(row.enrollmentId())), resolvedRules,
                    payments.getOrDefault(row.studentId(), PaymentsStanding.NOT_VERIFIED),
                    documents.get(row.studentId()).complete(), rounding));
        }
        return assessments;
    }

    private ClosureStudentAssessment assessRow(EnrollmentRow row, EvaluationScheme scheme, int courseworkCount,
            Integer maxFinalExamAttempts,
            List<GradeItem> items, boolean free, Optional<PrerequisiteBatchResult> prerequisites,
            Optional<ResolvedGradingRuleSet> resolvedRules, PaymentsStanding payments, boolean documentsComplete,
            GradeRoundingRule rounding) {
        boolean prerequisitesMet = prerequisites.map(PrerequisiteBatchResult::met).orElse(true);
        Boolean correlativesOk = prerequisites.map(PrerequisiteBatchResult::met).orElse(null);
        EnrollmentStatus current = CourseworkOutcomeCalculator.isRebuildable(row.status(), row.finalGradeType())
                ? EnrollmentStatus.ENROLLED : row.status();
        GradingRuleDecision ruleDecision = decideByRules(resolvedRules, scheme, courseworkCount, items, current);
        Optional<CourseworkOutcome> calculated = scheme == null ? Optional.empty()
                : outcomeCalculator.promotionPolicy().discardExpiredPromotion(
                        resolvedRules.isPresent() ? ruleDecision.outcome()
                                : outcomeCalculator.calculate(scheme, courseworkCount, items, current, maxFinalExamAttempts, rounding),
                        row.promotionExpired());
        RequirementGatedOutcome gated = outcomeCalculator.promotionPolicy()
                .holdApprovalUntilRequirementsMet(calculated, () -> approvalRequirementsEvaluator.evaluate(
                        new ApprovalRequirementContext(() -> prerequisitesMet)));
        boolean promotionCandidate = calculated.filter(CourseworkOutcome::isPromotion).isPresent();
        boolean promotionAwaitingRequirements = promotionCandidate && !gated.pendingRequirements().isEmpty();
        Optional<CourseworkOutcome> closureOutcome = promotionAwaitingRequirements ? calculated : gated.outcome();
        boolean forcedToFinal = !promotionAwaitingRequirements && gated.forcedFinalCondition().isPresent();
        var finalCondition = closureConditionPolicy.decideFinalCondition(
                closureOutcome, forcedToFinal, current, free, payments, documentsComplete, promotionAwaitingRequirements);
        Grade promotionGrade = finalCondition
                .filter(condition -> condition == ClosureFinalCondition.PROMOTES
                        || condition == ClosureFinalCondition.PROMOTION_CONDITIONAL)
                .flatMap(condition -> closureOutcome)
                .map(CourseworkOutcome::finalScore)
                .orElse(null);
        List<ClosureAlert> alerts = gated.alerts();
        Optional<AppliedGradingRule> appliedRule = finalCondition
                .filter(condition -> condition != ClosureFinalCondition.FREE)
                .flatMap(condition -> ruleDecision.appliedRule());
        return new ClosureStudentAssessment(row.enrollmentId(), row.studentId(), finalCondition, promotionGrade,
                !free, promotionCandidate, payments, documentsComplete, correlativesOk, prerequisites, alerts, appliedRule);
    }

    private GradingRuleDecision decideByRules(Optional<ResolvedGradingRuleSet> resolvedRules, EvaluationScheme scheme,
            int courseworkCount, List<GradeItem> items, EnrollmentStatus current) {
        if (scheme == null || !CourseworkOutcomeCalculator.isCalculable(current)) {
            return GradingRuleDecision.none();
        }
        if (resolvedRules.isPresent()) {
            return ruleDecider.decideWithAssignedRuleSet(resolvedRules.get(), scheme, courseworkCount, items);
        }
        return new GradingRuleDecision(Optional.empty(), ruleDecider.findAppliedSystemTemplateRule(scheme, courseworkCount, items));
    }

    private Map<Long, List<GradeItem>> groupByEnrollment(List<GradeItem> items, Function<GradeItem, Long> enrollmentIdOf) {
        Map<Long, List<GradeItem>> byEnrollment = new HashMap<>();
        items.forEach(item -> byEnrollment.computeIfAbsent(enrollmentIdOf.apply(item), key -> new ArrayList<>()).add(item));
        return byEnrollment;
    }

    private record EnrollmentRow(Long enrollmentId, Long studentId, EnrollmentStatus status, FinalGradeType finalGradeType,
                                boolean promotionExpired) {
    }
}
