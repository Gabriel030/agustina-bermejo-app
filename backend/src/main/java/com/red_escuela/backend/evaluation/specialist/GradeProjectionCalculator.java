package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.SectionTermEndFinder;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.enrollment.api.SectionEnrollmentFinder;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.evaluation.api.GradeProjectionView;
import com.red_escuela.backend.evaluation.api.GradeProjectionView.Goal;
import com.red_escuela.backend.evaluation.api.GradeProjectionView.GoalKind;
import com.red_escuela.backend.evaluation.domain.ResolvedGradingRuleSet;
import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.evaluation.entity.GradeAggregationMethod;
import com.red_escuela.backend.evaluation.entity.GradeItem;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.evaluation.policy.CourseworkOutcomeCalculator;
import com.red_escuela.backend.evaluation.policy.GradeProjectionPolicy;
import com.red_escuela.backend.evaluation.repository.GradeItemRepository;
import com.red_escuela.backend.evaluation.rules.RuleInstance;
import com.red_escuela.backend.evaluation.rules.RuleInstanceKind;
import com.red_escuela.backend.evaluation.rules.RuleOutcome;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.domain.GradeRoundingRule;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.IntStream;

@Service
@Transactional(readOnly = true)
public class GradeProjectionCalculator {

    private final SectionEnrollmentFinder sectionEnrollmentFinder;
    private final GradeItemRepository gradeItemRepository;
    private final PublishedGradeItemSelector publishedGradeItemSelector;
    private final SectionEvaluationSchemeLoader schemeLoader;
    private final ApprovedCourseworkCountFinder courseworkCountFinder;
    private final SectionGradingRuleSetResolver ruleSetResolver;
    private final SectionTermEndFinder sectionTermEndFinder;
    private final ClosureGradingRuleDecider ruleDecider;
    private final GradeRoundingResolver gradeRoundingResolver;
    private final CourseworkOutcomeCalculator outcomeCalculator = new CourseworkOutcomeCalculator();
    private final GradeProjectionPolicy projectionPolicy = new GradeProjectionPolicy();

    public GradeProjectionCalculator(SectionEnrollmentFinder sectionEnrollmentFinder,
                                      GradeItemRepository gradeItemRepository,
                                      PublishedGradeItemSelector publishedGradeItemSelector,
                                      SectionEvaluationSchemeLoader schemeLoader,
                                      ApprovedCourseworkCountFinder courseworkCountFinder,
                                      SectionGradingRuleSetResolver ruleSetResolver,
                                      SectionTermEndFinder sectionTermEndFinder,
                                      ClosureGradingRuleDecider ruleDecider,
                                      GradeRoundingResolver gradeRoundingResolver) {
        this.sectionEnrollmentFinder = sectionEnrollmentFinder;
        this.gradeItemRepository = gradeItemRepository;
        this.publishedGradeItemSelector = publishedGradeItemSelector;
        this.schemeLoader = schemeLoader;
        this.courseworkCountFinder = courseworkCountFinder;
        this.ruleSetResolver = ruleSetResolver;
        this.sectionTermEndFinder = sectionTermEndFinder;
        this.ruleDecider = ruleDecider;
        this.gradeRoundingResolver = gradeRoundingResolver;
    }

    public GradeProjectionView calculateProgramEnrollment(Long enrollmentId) {
        SubjectSectionEnrollment enrollment = sectionEnrollmentFinder.findProgramEnrollment(enrollmentId);
        EnrollmentStatus status = enrollment.getStatus();
        if (status != EnrollmentStatus.ENROLLED && status != EnrollmentStatus.IN_PROGRESS) {
            return GradeProjectionView.notApplicable();
        }
        SubjectSection section = enrollment.getSubjectSection();
        EvaluationScheme scheme = schemeLoader.ofProgramSection(section);
        if (scheme == null || enrollment.isPromotionExpired()) {
            return GradeProjectionView.noData();
        }
        int exams = scheme.getExamCountExpected() == null ? 0 : scheme.getExamCountExpected();
        int coursework = courseworkCountFinder.findExpectedCount(SectionKind.PROGRAM, section.getId());
        Optional<Map<RuleInstance, Grade>> loaded = loadedGradesOf(enrollmentId, section.getId(), exams, coursework);
        if (loaded.isEmpty() || loaded.get().isEmpty()) {
            return GradeProjectionView.noData();
        }
        List<RuleInstance> slots = slotsOf(exams, coursework);
        if (loaded.get().size() == slots.size()) {
            return GradeProjectionView.notApplicable();
        }
        boolean hasFinal = Boolean.TRUE.equals(scheme.getHasFinal());
        Optional<ResolvedGradingRuleSet> rules = resolveRuleSet(section);
        if (!canProject(scheme, rules, hasFinal)) {
            return GradeProjectionView.noData();
        }
        GradeRoundingRule rounding = gradeRoundingResolver.ofProgramSection(section);
        Decision decision = grades -> {
            List<GradeItem> items = itemsOf(grades);
            if (rules.isPresent()) {
                return ruleDecider.decideWithAssignedRuleSet(rules.get(), scheme, coursework, items)
                        .outcome().map(outcome -> outcome.status());
            }
            return outcomeCalculator
                    .calculate(scheme, coursework, items, status, section.getSubject().getMaxFinalExamAttempts(), rounding)
                    .map(outcome -> outcome.status());
        };
        List<Goal> goals = new ArrayList<>();
        Optional<Goal> passing = projectionPolicy.project(
                hasFinal ? GoalKind.REGULARITY : GoalKind.APPROVAL, slots, loaded.get(),
                decision.reaches(hasFinal
                        ? List.of(EnrollmentStatus.REGULAR, EnrollmentStatus.APPROVED)
                        : List.of(EnrollmentStatus.APPROVED)));
        if (passing.isEmpty()) {
            return GradeProjectionView.noData();
        }
        if (hasFinal) {
            projectionPolicy.project(GoalKind.PROMOTION, slots, loaded.get(), decision.reaches(List.of(EnrollmentStatus.APPROVED)))
                    .ifPresent(goals::add);
        }
        goals.add(passing.get());
        return new GradeProjectionView(GradeProjectionView.State.PROJECTED, hasFinal, coursework, List.copyOf(goals));
    }

    private boolean canProject(EvaluationScheme scheme, Optional<ResolvedGradingRuleSet> rules, boolean hasFinal) {
        if (rules.isEmpty()) {
            return scheme.getAggregationMethod() == null || scheme.getAggregationMethod() == GradeAggregationMethod.SIMPLE_AVERAGE;
        }
        boolean sendsToFinalWithoutOne = !hasFinal && rules.get().ruleSet().rules().stream()
                .anyMatch(rule -> rule.outcome() == RuleOutcome.GOES_TO_FINAL);
        return !sendsToFinalWithoutOne && projectionPolicy.allowsProjection(rules.get().ruleSet());
    }

    private Optional<ResolvedGradingRuleSet> resolveRuleSet(SubjectSection section) {
        Long ruleSetId = section.effectiveGradingRuleSetId();
        if (ruleSetId == null) {
            return Optional.empty();
        }
        return ruleSetResolver.resolve(ruleSetId, sectionTermEndFinder.termStartDate(SectionKind.PROGRAM, section.getId()));
    }

    private Optional<Map<RuleInstance, Grade>> loadedGradesOf(Long enrollmentId, Long sectionId, int exams, int coursework) {
        List<GradeItem> published = publishedGradeItemSelector.selectPublished(
                SectionKind.PROGRAM, sectionId, gradeItemRepository.findByProgramSubjectSectionEnrollmentId(enrollmentId));
        Map<RuleInstance, Grade> loaded = new HashMap<>();
        for (GradeItem item : published) {
            if (item.getType() == GradeItemType.FINAL || item.getScore() == null) {
                continue;
            }
            int expected = item.getType() == GradeItemType.EXAM ? exams : coursework;
            Integer sequence = item.getSequenceNumber();
            if (sequence == null || sequence < 1 || sequence > expected) {
                return Optional.empty();
            }
            RuleInstance slot = item.getType() == GradeItemType.EXAM ? RuleInstance.exam(sequence) : RuleInstance.coursework(sequence);
            if (loaded.put(slot, item.getScore()) != null) {
                return Optional.empty();
            }
        }
        return Optional.of(loaded);
    }

    private static List<RuleInstance> slotsOf(int exams, int coursework) {
        List<RuleInstance> slots = new ArrayList<>();
        IntStream.rangeClosed(1, exams).mapToObj(RuleInstance::exam).forEach(slots::add);
        IntStream.rangeClosed(1, coursework).mapToObj(RuleInstance::coursework).forEach(slots::add);
        return slots;
    }

    private static List<GradeItem> itemsOf(Map<RuleInstance, Grade> grades) {
        return grades.entrySet().stream().map(entry -> {
            GradeItem item = new GradeItem();
            item.setType(entry.getKey().kind() == RuleInstanceKind.EXAM ? GradeItemType.EXAM : GradeItemType.TP);
            item.setSequenceNumber(entry.getKey().number());
            item.setScore(entry.getValue());
            return item;
        }).toList();
    }

    private interface Decision {

        Optional<EnrollmentStatus> of(Map<RuleInstance, Grade> grades);

        default Predicate<Map<RuleInstance, Grade>> reaches(List<EnrollmentStatus> statuses) {
            return grades -> of(grades).filter(statuses::contains).isPresent();
        }
    }
}
