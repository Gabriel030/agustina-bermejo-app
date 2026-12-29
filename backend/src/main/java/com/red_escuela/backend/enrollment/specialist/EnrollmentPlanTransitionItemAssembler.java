package com.red_escuela.backend.enrollment.specialist;

import com.red_escuela.backend.academicstructure.api.PlanMappingItemView;
import com.red_escuela.backend.enrollment.api.ApprovalSource;
import com.red_escuela.backend.enrollment.api.CourseworkEntry;
import com.red_escuela.backend.enrollment.api.SubjectStanding;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.plantransition.EnrollmentPlanTransitionItem;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionApprovalSource;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionItemOutcome;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.enrollment.policy.PendingState;
import com.red_escuela.backend.enrollment.policy.PendingSubjectView;
import com.red_escuela.backend.enrollment.policy.TransitionCourseStatus;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

public class EnrollmentPlanTransitionItemAssembler {

    public List<EnrollmentPlanTransitionItem> itemsOf(List<PendingSubjectView> simulation,
                                                      List<PlanMappingItemView> mapping,
                                                      Map<Long, SubjectStanding> history,
                                                      Map<Long, TransitionCourseStatus> openCoursework,
                                                      Set<Long> openExamBoardSubjectIds) {
        Map<Long, EnrollmentPlanTransitionItem> items = new LinkedHashMap<>();
        for (PendingSubjectView view : simulation) {
            items.put(view.subjectId(), simulatedItem(view, mapping, history));
        }
        Map<Long, TransitionCourseStatus> protectedSubjects = new TreeMap<>(openCoursework);
        openExamBoardSubjectIds.forEach(id -> protectedSubjects.put(id, TransitionCourseStatus.REGULAR_FINAL_PENDING));
        protectedSubjects.forEach((subjectId, status) -> protect(items, mapping, subjectId, status));
        return List.copyOf(items.values());
    }

    private EnrollmentPlanTransitionItem simulatedItem(PendingSubjectView view, List<PlanMappingItemView> mapping,
                                                       Map<Long, SubjectStanding> history) {
        Long sourceId = view.state() == PendingState.TRANSFERRED
                ? transferSourceOf(view.subjectId(), mapping, history)
                : null;
        SubjectStanding standing = history.getOrDefault(sourceId == null ? view.subjectId() : sourceId,
                SubjectStanding.NONE);
        return new EnrollmentPlanTransitionItem(view.subjectId(), sourceId, outcomeOf(view.state()),
                sourceOf(standing), approvedOnOf(standing), gradeOf(standing), false);
    }

    private Long transferSourceOf(Long subjectId, List<PlanMappingItemView> mapping,
                                  Map<Long, SubjectStanding> history) {
        return mapping.stream()
                .filter(item -> Objects.equals(item.toSubjectId(), subjectId) && item.fromSubjectId() != null)
                .map(PlanMappingItemView::fromSubjectId)
                .filter(sourceId -> history.getOrDefault(sourceId, SubjectStanding.NONE).isApproved())
                .findFirst()
                .orElse(null);
    }

    private void protect(Map<Long, EnrollmentPlanTransitionItem> items, List<PlanMappingItemView> mapping,
                         Long subjectId, TransitionCourseStatus status) {
        if (status == TransitionCourseStatus.IN_PROGRESS) {
            EnrollmentPlanTransitionItem current = items.get(subjectId);
            items.put(subjectId, legacyItem(subjectId, null,
                    current == null ? PlanTransitionItemOutcome.STILL_REQUIRED : current.outcome()));
            return;
        }
        Long replacementId = mapping.stream()
                .filter(item -> Objects.equals(item.fromSubjectId(), subjectId) && item.carryRegularity())
                .map(PlanMappingItemView::toSubjectId)
                .filter(toSubjectId -> toSubjectId != null && !toSubjectId.equals(subjectId))
                .findFirst()
                .orElse(null);
        if (replacementId == null) {
            items.put(subjectId, legacyItem(subjectId, null, PlanTransitionItemOutcome.LEGACY_FINAL_ALLOWED));
            return;
        }
        items.remove(subjectId);
        items.put(replacementId, legacyItem(replacementId, subjectId, PlanTransitionItemOutcome.REGULARITY_CARRIED));
    }

    private EnrollmentPlanTransitionItem legacyItem(Long subjectId, Long sourceId, PlanTransitionItemOutcome outcome) {
        return new EnrollmentPlanTransitionItem(subjectId, sourceId, outcome, null, null, null, true);
    }

    private PlanTransitionItemOutcome outcomeOf(PendingState state) {
        return switch (state) {
            case APPROVED, KEPT_APPROVED -> PlanTransitionItemOutcome.KEPT_APPROVED;
            case TRANSFERRED -> PlanTransitionItemOutcome.TRANSFERRED_APPROVAL;
            case KEPT_OUT_OF_PLAN -> PlanTransitionItemOutcome.KEPT_OUT_OF_PLAN;
            case REQUIRED -> PlanTransitionItemOutcome.STILL_REQUIRED;
            case NEWLY_REQUIRED -> PlanTransitionItemOutcome.NEWLY_REQUIRED;
            case NO_LONGER_REQUIRED -> PlanTransitionItemOutcome.NO_LONGER_REQUIRED;
        };
    }

    private PlanTransitionApprovalSource sourceOf(SubjectStanding standing) {
        return standing.approvalSource() == null ? null
                : PlanTransitionApprovalSource.valueOf(standing.approvalSource().name());
    }

    private LocalDate approvedOnOf(SubjectStanding standing) {
        if (standing.approvalSource() == ApprovalSource.EQUIVALENCE) {
            return standing.equivalence().recognizedOn();
        }
        return standing.coursework().stream()
                .filter(entry -> entry.status() == EnrollmentStatus.APPROVED)
                .map(CourseworkEntry::finalScoreDate)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(null);
    }

    private Grade gradeOf(SubjectStanding standing) {
        return standing.isApproved() ? standing.approvedScore() : null;
    }
}
