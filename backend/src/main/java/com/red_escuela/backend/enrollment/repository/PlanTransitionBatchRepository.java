package com.red_escuela.backend.enrollment.repository;

import com.red_escuela.backend.enrollment.plantransition.PlanTransitionBatch;
import jakarta.persistence.LockModeType;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionBatchStatus;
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
}
