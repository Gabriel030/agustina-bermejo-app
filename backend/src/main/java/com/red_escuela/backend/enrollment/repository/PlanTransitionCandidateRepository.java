package com.red_escuela.backend.enrollment.repository;

import com.red_escuela.backend.enrollment.plantransition.PlanTransitionDecision;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionCandidate;
import com.red_escuela.backend.enrollment.policy.PlanTransitionRecommendation;
import com.red_escuela.backend.enrollment.policy.TransitionCategory;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PlanTransitionCandidateRepository
        extends JpaRepository<PlanTransitionCandidate, Long>, JpaSpecificationExecutor<PlanTransitionCandidate> {

    interface CategoryCount {
        TransitionCategory getCategory();

        long getTotal();
    }

    interface DecisionCount {
        PlanTransitionDecision getDecision();

        long getTotal();
    }

    interface RecommendationCount {
        PlanTransitionRecommendation getRecommendation();

        long getTotal();
    }

    Optional<PlanTransitionCandidate> findByIdAndBatchId(Long id, Long batchId);

    List<PlanTransitionCandidate> findByBatchIdOrderById(Long batchId);

    long countByBatchIdAndDecision(Long batchId, PlanTransitionDecision decision);

    @Query("""
            select c.decision as decision, count(c) as total from PlanTransitionCandidate c
            where c.batchId = :batchId group by c.decision
            """)
    List<DecisionCount> countByDecision(@Param("batchId") Long batchId);

    long countByBatchId(Long batchId);

    long countByBatchIdAndRecommendation(Long batchId, PlanTransitionRecommendation recommendation);

    @Query("""
            select cat as category, count(c) as total from PlanTransitionCandidate c join c.categories cat
            where c.batchId = :batchId group by cat
            """)
    List<CategoryCount> countByCategory(@Param("batchId") Long batchId);

    @Query("""
            select c.principalCategory as category, count(c) as total from PlanTransitionCandidate c
            where c.batchId = :batchId group by c.principalCategory
            """)
    List<CategoryCount> countByPrincipalCategory(@Param("batchId") Long batchId);

    @Query("""
            select c.recommendation as recommendation, count(c) as total from PlanTransitionCandidate c
            where c.batchId = :batchId group by c.recommendation
            """)
    List<RecommendationCount> countByRecommendation(@Param("batchId") Long batchId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            delete from PlanTransitionCandidate c
            where c.batchId = :batchId and (c.result is null
                or c.result <> com.red_escuela.backend.enrollment.plantransition.PlanTransitionResult.APPLIED)
            """)
    void deleteUnappliedByBatchId(@Param("batchId") Long batchId);
}
