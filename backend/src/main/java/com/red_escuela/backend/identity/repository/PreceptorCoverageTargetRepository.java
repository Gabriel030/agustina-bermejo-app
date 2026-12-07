package com.red_escuela.backend.identity.repository;

import com.red_escuela.backend.identity.entity.PreceptorCoverageTarget;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface PreceptorCoverageTargetRepository extends JpaRepository<PreceptorCoverageTarget, Long> {

    List<PreceptorCoverageTarget> findByCoverageIdInOrderByIdAsc(Collection<Long> coverageIds);

    @Query("select t from PreceptorCoverageTarget t, PreceptorCoverage c where t.coverageId = c.id"
            + " and c.replacementPersonId = :personId and c.status = com.red_escuela.backend.identity.entity.PreceptorCoverageStatus.ACTIVE"
            + " and c.startsOn <= :today and c.endsOn >= :today")
    List<PreceptorCoverageTarget> findInEffectByReplacementPersonId(@Param("personId") Long personId, @Param("today") LocalDate today);
}
