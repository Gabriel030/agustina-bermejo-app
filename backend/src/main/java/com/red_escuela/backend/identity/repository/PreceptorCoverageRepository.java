package com.red_escuela.backend.identity.repository;

import com.red_escuela.backend.identity.entity.PreceptorCoverageStatus;
import com.red_escuela.backend.identity.entity.PreceptorCoverage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface PreceptorCoverageRepository extends JpaRepository<PreceptorCoverage, Long> {

    List<PreceptorCoverage> findAllByOrderByStartsOnDescIdDesc();

    List<PreceptorCoverage> findByHolderPersonIdAndStatusAndStartsOnLessThanEqualAndEndsOnGreaterThanEqual(
            Long holderPersonId, PreceptorCoverageStatus status, LocalDate endsOn, LocalDate startsOn);

    List<PreceptorCoverage> findByStatusAndEndsOnLessThanAndExpiryNotifiedAtIsNullOrderByIdAsc(
            PreceptorCoverageStatus status, LocalDate today);
}
