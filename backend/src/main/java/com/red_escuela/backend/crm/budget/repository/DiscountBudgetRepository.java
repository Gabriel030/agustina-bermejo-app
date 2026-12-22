package com.red_escuela.backend.crm.budget.repository;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetCategory;
import com.red_escuela.backend.crm.budget.entity.DiscountBudget;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;

public interface DiscountBudgetRepository extends JpaRepository<DiscountBudget, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from DiscountBudget b where b.id = :id")
    Optional<DiscountBudget> findLockedById(@Param("id") Long id);

    Optional<DiscountBudget> findFirstByCategoryAndPeriodStartLessThanEqualAndPeriodEndGreaterThanEqual(DiscountBudgetCategory category, LocalDate start, LocalDate end);

    boolean existsByCategoryAndPeriodYearAndPeriodQuarter(DiscountBudgetCategory category, int periodYear, int periodQuarter);
}
