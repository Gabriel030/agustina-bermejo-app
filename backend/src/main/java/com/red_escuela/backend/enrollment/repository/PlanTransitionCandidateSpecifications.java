package com.red_escuela.backend.enrollment.repository;

import com.red_escuela.backend.enrollment.plantransition.PlanTransitionCandidate;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.policy.TransitionCategory;
import com.red_escuela.backend.enrollment.policy.TransitionVerdict;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

public final class PlanTransitionCandidateSpecifications {

    private PlanTransitionCandidateSpecifications() {
    }

    public static Specification<PlanTransitionCandidate> matching(Long batchId, Long cohortId, Integer entryYear,
                                                                  TransitionCategory category,
                                                                  TransitionVerdict verdict) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(builder.equal(root.get("batchId"), batchId));
            if (category != null) {
                predicates.add(builder.isMember(category, root.<java.util.Set<TransitionCategory>>get("categories")));
            }
            if (verdict != null) {
                predicates.add(builder.equal(root.get("verdict"), verdict));
            }
            if (cohortId != null || entryYear != null) {
                predicates.add(builder.exists(enrollmentSubquery(root, query, builder, cohortId, entryYear)));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static Predicate entryYearPredicate(CriteriaBuilder builder, Root<ProgramEnrollment> enrollment,
                                                Join<Object, Object> cohort, Integer entryYear) {
        Predicate declaredYear = builder.equal(enrollment.get("entryYear"), entryYear);
        Predicate withoutDeclaredYear = builder.isNull(enrollment.get("entryYear"));
        Predicate cohortStartsThatYear = builder.between(cohort.<LocalDate>get("cursadaStart"),
                LocalDate.of(entryYear, 1, 1), LocalDate.of(entryYear, 12, 31));
        return builder.or(declaredYear, builder.and(withoutDeclaredYear, cohortStartsThatYear));
    }

    private static Subquery<Long> enrollmentSubquery(Root<PlanTransitionCandidate> root,
                                                     jakarta.persistence.criteria.CriteriaQuery<?> query,
                                                     CriteriaBuilder builder, Long cohortId, Integer entryYear) {
        Subquery<Long> subquery = query.subquery(Long.class);
        Root<ProgramEnrollment> enrollment = subquery.from(ProgramEnrollment.class);
        Join<Object, Object> cohort = enrollment.join("programCohort", JoinType.LEFT);
        List<Predicate> predicates = new ArrayList<>();
        predicates.add(builder.equal(enrollment.get("id"), root.get("programEnrollmentId")));
        if (cohortId != null) {
            predicates.add(builder.equal(cohort.get("id"), cohortId));
        }
        if (entryYear != null) {
            predicates.add(entryYearPredicate(builder, enrollment, cohort, entryYear));
        }
        return subquery.select(enrollment.<Long>get("id")).where(predicates.toArray(Predicate[]::new));
    }
}
