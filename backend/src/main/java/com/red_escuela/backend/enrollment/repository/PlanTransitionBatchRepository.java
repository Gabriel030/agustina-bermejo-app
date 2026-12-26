package com.red_escuela.backend.enrollment.repository;

import com.red_escuela.backend.enrollment.plantransition.PlanTransitionBatch;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionBatchStatus;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PlanTransitionBatchRepository extends JpaRepository<PlanTransitionBatch, Long> {

    Optional<PlanTransitionBatch> findFirstByFromPlanIdAndToPlanIdAndStatusInOrderByIdDesc(Long fromPlanId, Long toPlanId,
                                                                                           Collection<PlanTransitionBatchStatus> statuses);

    boolean existsByFromPlanIdAndToPlanIdAndStatusIn(Long fromPlanId, Long toPlanId,
                                                     Collection<PlanTransitionBatchStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from PlanTransitionBatch b where b.id = :id")
    Optional<PlanTransitionBatch> findByIdForUpdate(@Param("id") Long id);

    @Query("select count(b) > 0 from PlanTransitionBatch b where (b.fromPlanId = :planId or b.toPlanId = :planId) and b.status in :statuses")
    boolean existsOpenOfPlan(@Param("planId") Long planId, @Param("statuses") Collection<PlanTransitionBatchStatus> statuses);
}
