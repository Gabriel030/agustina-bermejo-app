package com.red_escuela.backend.academicstructure.repository;

import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingStatus;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlanMapping;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface CurriculumPlanMappingRepository extends JpaRepository<CurriculumPlanMapping, Long> {

    List<CurriculumPlanMapping> findByToPlanIdOrderByFromPlanIdAscVersionDesc(Long toPlanId);

    List<CurriculumPlanMapping> findByStatusOrderByIdAsc(PlanMappingStatus status);

    Optional<CurriculumPlanMapping> findByFromPlanIdAndToPlanIdAndStatus(Long fromPlanId, Long toPlanId,
                                                                        PlanMappingStatus status);

    Optional<CurriculumPlanMapping> findByFromPlanIdAndToPlanIdAndStatusIn(Long fromPlanId, Long toPlanId,
                                                                          List<PlanMappingStatus> statuses);

    @Query("select coalesce(max(m.version), 0) from CurriculumPlanMapping m "
            + "where m.fromPlanId = :fromPlanId and m.toPlanId = :toPlanId")
    int findLastVersion(@Param("fromPlanId") Long fromPlanId, @Param("toPlanId") Long toPlanId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from CurriculumPlanMapping m where m.id = :id")
    Optional<CurriculumPlanMapping> findByIdForUpdate(@Param("id") Long id);
}
